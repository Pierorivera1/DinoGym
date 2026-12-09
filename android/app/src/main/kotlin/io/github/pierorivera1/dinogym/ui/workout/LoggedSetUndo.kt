package io.github.pierorivera1.dinogym.ui.workout

import io.github.pierorivera1.dinogym.data.repository.WorkoutRepository
import io.github.pierorivera1.dinogym.timer.RestTimer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** A set just logged with LOG SET, with what UNDO needs to put the workout back (decision 131). */
data class LoggedSet(
    val sessionId: String,
    val setId: String,
    val exerciseId: String,
    val exerciseName: String,
    /** 1-based, as logged. */
    val setIndex: Int,
    val targetSets: Int,
    val reps: Int,
    val weightKg: Double?,
    val note: String?,
    /** The exercise position the workout was on when the set was logged. */
    val positionBefore: Int,
)

/**
 * The last set logged, shared by the active exercise and the rest timer (two screens with
 * their own ViewModels), so UNDO works on whichever is showing: on the rest screen when the
 * set started a rest, on the exercise when it did not (rest 0:00, or ALL n SETS DONE).
 *
 * It lives in memory only: after the app is killed there is nothing to undo, and the set can
 * still be corrected or deleted from the done sets, as before.
 */
@Singleton
class LoggedSetUndo @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val restTimer: RestTimer,
) {
    private val _offer = MutableStateFlow<LoggedSet?>(null)
    private val _last = MutableStateFlow<LoggedSet?>(null)
    private val _undone = MutableStateFlow<LoggedSet?>(null)

    /** The set UNDO is offered for, until the bar times out or UNDO is tapped. */
    val offer: StateFlow<LoggedSet?> = _offer.asStateFlow()

    /** The last set logged in this run of the app, for "set 1 of pull-ups done" on the rest screen. */
    val last: StateFlow<LoggedSet?> = _last.asStateFlow()

    /** A set UNDO removed, for the active exercise to put back in its card; see [takeUndone]. */
    val undone: StateFlow<LoggedSet?> = _undone.asStateFlow()

    /** LOG SET wrote [set]: offer UNDO for it (replacing any older offer). */
    fun logged(set: LoggedSet) {
        _last.value = set
        _offer.value = set
    }

    /** The UNDO bar timed out. A newer offer is left alone. */
    fun expire(setId: String) {
        _offer.compareAndSet(_offer.value?.takeIf { it.setId == setId } ?: return, null)
    }

    /** The workout ended: nothing to undo any more. */
    fun clear() {
        _offer.value = null
        _last.value = null
        _undone.value = null
    }

    /**
     * UNDO: deletes the set (the repository renumbers the rest), moves the workout back to the
     * exercise it was logged on, and cancels the rest it started, which takes the rest screen
     * back to the exercise. Runs once per offer: a second tap finds no offer.
     */
    suspend fun undo(setId: String) {
        val set = _offer.value?.takeIf { it.setId == setId } ?: return
        if (!_offer.compareAndSet(set, null)) return
        if (_last.value?.setId == setId) _last.value = null
        workoutRepository.deleteSet(set.setId)
        workoutRepository.setCurrentPosition(set.sessionId, set.positionBefore)
        _undone.value = set
        restTimer.cancel()
    }

    /** The active exercise took the undone set's values into its card. */
    fun takeUndone(): LoggedSet? = _undone.value?.also { _undone.compareAndSet(it, null) }
}
