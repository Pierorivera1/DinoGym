package io.github.pierorivera1.dinogym.ui.workout

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.pierorivera1.dinogym.R
import io.github.pierorivera1.dinogym.data.repository.ActiveWorkout
import io.github.pierorivera1.dinogym.data.repository.RoutineRepository
import io.github.pierorivera1.dinogym.data.repository.WeightStepRepository
import io.github.pierorivera1.dinogym.data.repository.WorkoutRepository
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.domain.rules.SetWeightRules
import io.github.pierorivera1.dinogym.timer.RestCountdown
import io.github.pierorivera1.dinogym.timer.RestTimer
import io.github.pierorivera1.dinogym.timer.RestTimerState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/** One-off requests from the workout ViewModels to the screen: navigation and haptics. */
sealed interface WorkoutEvent {
    /** A set was saved: a confirm haptic, a stronger one when set 1 earned NEW BEST (decision 125). */
    data class SetLogged(val newBest: Boolean) : WorkoutEvent

    /** The workout was saved: show its summary. */
    data class Finished(val sessionId: String) : WorkoutEvent

    /** There is no workout any more (discarded, or gone): go Home. */
    data object Exit : WorkoutEvent
}

/** The workout from the repository, with a loading state so "not loaded yet" is not "none". */
internal sealed interface WorkoutLoad {
    data object Loading : WorkoutLoad
    data object Missing : WorkoutLoad
    data class Ready(
        val workout: ActiveWorkout,
        /** Each exercise's weight step, and whether the weight hint shows (decision 130). */
        val weightSteps: Map<String, Double> = emptyMap(),
        val weightHint: Boolean = false,
    ) : WorkoutLoad
}

/**
 * The active exercise screen. Every logged set is written to Room at once (the repository
 * does it), so the workout survives the app being killed. After a set it starts the rest
 * timer with the exercise's rest time and moves on to the next exercise when the sets are done;
 * after the last one it waits for FINISH WORKOUT (decision 131). What is typed for the set not logged yet
 * (stepper values and note) is kept in [SavedStateHandle] to survive process death too.
 */
@HiltViewModel
class WorkoutViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val routineRepository: RoutineRepository,
    private val restTimer: RestTimer,
    private val weightSteps: WeightStepRepository,
    private val setUndo: LoggedSetUndo,
    private val app: Application,
    clock: Clock,
    savedState: SavedStateHandle,
) : ViewModel() {

    private val load: StateFlow<WorkoutLoad> = combine(
        workoutRepository.observeActiveWorkout(),
        weightSteps.observeSteps(),
        weightSteps.observeHintShown(),
    ) { workout, steps, hint -> if (workout == null) WorkoutLoad.Missing else WorkoutLoad.Ready(workout, steps, hint) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, WorkoutLoad.Loading)

    private val typed = WorkoutDraftStore(savedState)
    private val sheet = MutableStateFlow<WorkoutSheet>(WorkoutSheet.None)

    /** ONE MORE SET on a complete exercise: the card is back for that set (decision 131). */
    private val extraSet = MutableStateFlow<ExtraSet?>(null)

    /** The sheet, the extra set card and the UNDO offer, joined so [state] combines five flows. */
    private val screenExtras = combine(sheet, extraSet, setUndo.offer) { sheet, extra, undo -> Triple(sheet, extra, undo) }

    /** The running rest, after the saved one has loaded at launch. */
    private val rest: Flow<RestTimerState?> = flow {
        restTimer.awaitRestored()
        emitAll(restTimer.state)
    }

    /** The clock and the rest, joined because one second moves both. */
    private val time = combine(secondTicker(clock), rest) { now, rest -> now to rest }

    private val eventChannel = Channel<WorkoutEvent>(Channel.BUFFERED)

    /** Navigation requests; the screen collects them once each. */
    val events: Flow<WorkoutEvent> = eventChannel.receiveAsFlow()

    /** One write at a time, so a double tap does not log two sets or finish twice. */
    private val writes = OneAtATime()

    /** Set when this screen ends the workout, so the session disappearing is not treated as "gone". */
    private var ending = false

    val state: StateFlow<WorkoutUiState> = combine(load, typed.draftFlow, typed.noteFlow, screenExtras, time) { load, draft, note, extras, (now, rest) ->
        when (load) {
            is WorkoutLoad.Ready -> WorkoutStateMapper.map(
                load.workout, now, draft, note, extras.first,
                weightSteps = load.weightSteps, weightHint = load.weightHint,
                extraSet = extras.second, undo = extras.third,
            ).copy(rest = inlineRest(rest, now))
            else -> WorkoutUiState(isLoading = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutUiState())

    init {
        viewModelScope.launch {
            load.collect { if (it is WorkoutLoad.Missing && !ending) eventChannel.send(WorkoutEvent.Exit) }
        }
        // UNDO (here or on the rest screen) puts the set's values back in the card to change them.
        viewModelScope.launch {
            setUndo.undone.collect { if (it != null) restoreUndone() }
        }
    }

    private fun restoreUndone() {
        val set = setUndo.takeUndone() ?: return
        typed.draft = SetDraft(set.exerciseId, set.setIndex, set.reps, set.weightKg)
        typed.note = set.note.orEmpty()
        extraSet.value = if (WorkoutRules.undoNeedsExtraCard(set.setIndex, set.targetSets)) ExtraSet(set.exerciseId, set.setIndex) else null
    }

    private val workout: ActiveWorkout? get() = (load.value as? WorkoutLoad.Ready)?.workout

    /** The − / + step of [exerciseId]'s weight (decision 130). */
    private fun stepOf(exerciseId: String): Double =
        WeightStepRepository.stepFor((load.value as? WorkoutLoad.Ready)?.weightSteps.orEmpty(), exerciseId)

    /** − / + on the reps stepper. Reps never go below 0. */
    fun changeReps(delta: Int) = editDraft { it.copy(reps = (it.reps + delta).coerceAtLeast(0)) }

    /** − / + on the weight stepper, in kilograms. Stays within 0–500 kg (decision 130). */
    fun changeWeight(deltaKg: Double) = editDraft { it.copy(weightKg = SetWeightRules.nudge(it.weightKg ?: 0.0, 1, deltaKg)) }

    /** Tapping the weight in the set card: the weight sheet, starting at the card's value. */
    fun openWeight() {
        val w = workout ?: return
        val ex = w.currentExercise ?: return
        val values = WorkoutStateMapper.currentValues(w, ex, typed.draft)
        val kg = values.weightKg ?: return
        sheet.value = WorkoutSheet.Weight(values.setIndex, ex.exercise.name, kg, stepOf(ex.exercise.id))
    }

    /**
     * DONE in the weight sheet: [weightKg] goes into the set being logged (it is not logged yet),
     * and [stepKg] becomes the exercise's step when it changed.
     */
    fun saveWeight(weightKg: Double, stepKg: Double) {
        val open = sheet.value as? WorkoutSheet.Weight ?: return
        val exerciseId = workout?.currentExercise?.exercise?.id ?: return
        sheet.value = WorkoutSheet.None
        editDraft { it.copy(weightKg = SetWeightRules.round(weightKg).coerceIn(SetWeightRules.MIN_KG, SetWeightRules.MAX_KG)) }
        viewModelScope.launch {
            if (stepKg != open.stepKg) weightSteps.setStep(exerciseId, stepKg)
            weightSteps.markWeightTyped()
        }
    }

    private fun editDraft(change: (SetDraft) -> SetDraft) {
        val w = workout ?: return
        val ex = w.currentExercise ?: return
        typed.draft = change(WorkoutStateMapper.currentValues(w, ex, typed.draft))
    }

    /**
     * LOG SET: writes the set, then rests (unless the rest is 0:00 or the workout stays on a
     * complete exercise), moving to the next exercise that is not done once this one has all
     * its sets. After the last one it stays, for FINISH WORKOUT (decision 131). The rest shows
     * in the small box at the bottom of this screen, with UNDO above it.
     */
    fun logSet() {
        val w = workout ?: return
        val ex = w.currentExercise ?: return
        if (ex.exercise.kind == ExerciseKind.SHOW_ONLY) return moveOn()
        if (ending) return
        writes.launch(viewModelScope) {
            val values = WorkoutStateMapper.currentValues(w, ex, typed.draft)
            // The same rule as the NEW BEST tag on set 1 of the logged sets list.
            val newBest = ex.loggedSets.isEmpty() && ex.isNewBest(values.reps, values.weightKg)
            val note = typed.note.trim().ifEmpty { null }
            val setId = workoutRepository.logSet(w.session.id, ex.exercise.id, values.reps, values.weightKg, note)
            eventChannel.send(WorkoutEvent.SetLogged(newBest))
            typed.clear()
            extraSet.value = null
            val position = w.session.currentPosition
            val progress = WorkoutStateMapper.progressOf(w).toMutableList()
            progress[position] = progress[position].copy(logged = progress[position].logged + 1)
            val next = WorkoutRules.afterLog(position, progress)
            setUndo.logged(
                LoggedSet(
                    sessionId = w.session.id,
                    setId = setId,
                    exerciseId = ex.exercise.id,
                    exerciseName = ex.exercise.name,
                    setIndex = ex.loggedSets.size + 1,
                    targetSets = ex.routineExercise.sets,
                    reps = values.reps,
                    weightKg = values.weightKg,
                    note = note,
                    positionBefore = position,
                ),
            )
            if (next != position) workoutRepository.setCurrentPosition(w.session.id, next)
            val rest = ex.routineExercise.restSeconds
            if (rest > 0 && WorkoutRules.restsAfterLog(position, next, progress)) {
                // The rest runs in the small box at the bottom of this screen, not on its own screen.
                restTimer.start(rest, nextLabel(w, next, progress[next].logged + 1))
            }
        }
    }

    /**
     * SKIP, DONE on a show-only exercise, or NEXT EXERCISE: the next exercise that is not done,
     * or past the last one, where FINISH WORKOUT waits (decision 131: no finishing by itself).
     */
    fun moveOn() {
        val w = workout ?: return
        if (ending) return
        writes.launch(viewModelScope) {
            typed.clear()
            extraSet.value = null
            workoutRepository.setCurrentPosition(w.session.id, WorkoutRules.moveOn(w.session.currentPosition, WorkoutStateMapper.progressOf(w)))
        }
    }

    /** Tapping the EXERCISE bar. */
    fun openExerciseList() {
        sheet.value = WorkoutSheet.ExerciseList
    }

    /** A row of the exercise list, or GO TO IT: jumps to that exercise; what was typed is dropped. */
    fun goTo(position: Int) {
        val w = workout ?: return
        sheet.value = WorkoutSheet.None
        if (ending || position == w.session.currentPosition || position !in w.exercises.indices) return
        writes.launch(viewModelScope) {
            typed.clear()
            extraSet.value = null
            workoutRepository.setCurrentPosition(w.session.id, position)
        }
    }

    /** ONE MORE SET on a complete exercise: the card comes back for a set past the target. */
    fun oneMoreSet() {
        val ex = workout?.currentExercise ?: return
        extraSet.value = ExtraSet(ex.exercise.id, ex.loggedSets.size + 1)
    }

    /** FINISH WORKOUT: saves and finishes like SAVE AND FINISH; with nothing logged it asks (✕ sheet). */
    fun finishWorkout() {
        val w = workout ?: return
        if (w.exercises.none { it.loggedSets.isNotEmpty() }) return requestEnd()
        saveAndFinish()
    }

    /** UNDO in the bar shown here (no rest was started for the set). */
    fun undo(setId: String) {
        viewModelScope.launch { setUndo.undo(setId) }
    }

    fun undoTimedOut(setId: String) = setUndo.expire(setId)

    /** "Pull-ups, set 2 of 2", for the rest notification and the rest screen. */
    private fun nextLabel(w: ActiveWorkout, position: Int, setIndex: Int): String {
        val next = w.exercises.getOrNull(position) ?: return ""
        if (next.exercise.kind == ExerciseKind.SHOW_ONLY) return next.exercise.name
        return app.getString(R.string.rest_next_set, next.exercise.name, setIndex, next.routineExercise.sets)
    }

    fun openRestPicker() {
        val ex = workout?.currentExercise ?: return
        sheet.value = WorkoutSheet.RestPicker(ex.routineExercise.restSeconds)
    }

    /** SAVE in the rest picker: the new rest for this exercise in this routine. */
    fun saveRest(seconds: Int) {
        val ex = workout?.currentExercise ?: return
        sheet.value = WorkoutSheet.None
        viewModelScope.launch { routineRepository.setRestSeconds(ex.routineExercise.id, seconds) }
    }

    fun openNote() {
        sheet.value = WorkoutSheet.Note(typed.note)
    }

    /** SAVE in the note sheet: kept until the next set is logged, then saved with it. */
    fun saveNote(text: String) {
        typed.note = text
        sheet.value = WorkoutSheet.None
    }

    /** Tapping a done set: opens it to correct or delete. */
    fun openSet(setId: String) {
        val w = workout ?: return
        val ex = w.currentExercise ?: return
        val set = ex.loggedSets.firstOrNull { it.id == setId } ?: return
        sheet.value = WorkoutSheet.EditSet(
            set.id, set.setIndex, set.reps, set.weightKg,
            showsWeight = w.showsWeightField(ex),
            stepKg = stepOf(ex.exercise.id),
        )
    }

    fun saveSet(setId: String, reps: Int, weightKg: Double?) {
        val set = workout?.currentExercise?.loggedSets?.firstOrNull { it.id == setId }
        sheet.value = WorkoutSheet.None
        viewModelScope.launch { workoutRepository.updateSet(setId, reps, weightKg, set?.note) }
    }

    fun deleteSet(setId: String) {
        sheet.value = WorkoutSheet.None
        viewModelScope.launch { workoutRepository.deleteSet(setId) }
    }

    /** The ✕, and system Back. */
    /** −15s / +15s in the rest box. */
    fun addRestSeconds(delta: Int) = restTimer.addSeconds(delta)

    /** SKIP in the rest box. */
    fun skipRest() = restTimer.cancel()

    fun requestEnd() {
        sheet.value = WorkoutSheet.End
    }

    fun closeSheet() {
        sheet.value = WorkoutSheet.None
    }

    /** System Back: closes an open sheet, otherwise asks to end the workout (like ✕). */
    fun onBack() {
        if (sheet.value != WorkoutSheet.None) closeSheet() else requestEnd()
    }

    /** SAVE AND FINISH in the end sheet. */
    fun saveAndFinish() {
        val w = workout ?: return
        sheet.value = WorkoutSheet.None
        if (ending) return
        writes.launch(viewModelScope) { finish(w.session.id) }
    }

    /** DISCARD in the end sheet: the session and its sets are soft-deleted; the cycle stays. */
    fun discard() {
        val w = workout ?: return
        sheet.value = WorkoutSheet.None
        if (ending) return
        writes.launch(viewModelScope) {
            ending = true
            setUndo.clear()
            restTimer.cancel()
            workoutRepository.discardSession(w.session.id)
            eventChannel.send(WorkoutEvent.Exit)
        }
    }

    /** Ends the workout once: a second call (a late tap) does nothing, so Finished is sent once. */
    private suspend fun finish(sessionId: String) {
        if (ending) return
        ending = true
        setUndo.clear()
        restTimer.cancel()
        workoutRepository.finishSession(sessionId)
        eventChannel.send(WorkoutEvent.Finished(sessionId))
    }
}

/** The rest box's state: null with no rest, or once it reaches 0:00 (the alarm then alerts and clears it). */
internal fun inlineRest(rest: RestTimerState?, nowMillis: Long): InlineRestUi? {
    rest ?: return null
    val remaining = RestCountdown.remainingSeconds(rest.endsAtMillis, nowMillis)
    return if (remaining > 0) InlineRestUi(remaining, rest.totalSeconds) else null
}
