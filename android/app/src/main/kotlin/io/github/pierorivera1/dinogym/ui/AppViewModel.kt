package io.github.pierorivera1.dinogym.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.pierorivera1.dinogym.data.repository.RoutineRepository
import io.github.pierorivera1.dinogym.data.repository.WorkoutRepository
import io.github.pierorivera1.dinogym.data.settings.SettingsRepository
import io.github.pierorivera1.dinogym.timer.RestTimer
import io.github.pierorivera1.dinogym.ui.components.WorkoutBarUi
import io.github.pierorivera1.dinogym.ui.navigation.resumeScreens
import io.github.pierorivera1.dinogym.ui.theme.ThemeMode
import io.github.pierorivera1.dinogym.ui.workout.inlineRest
import io.github.pierorivera1.dinogym.ui.workout.secondTicker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/**
 * The app shell's ViewModel (scoped to the activity): the theme, what to reopen at launch,
 * and the bottom bar's START, which works from any tab.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AppViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val routineRepository: RoutineRepository,
    settingsRepository: SettingsRepository,
    restTimer: RestTimer,
    clock: Clock,
) : ViewModel() {

    /**
     * The workout bar above the tabs (decision 133): the open workout, and its rest while one
     * runs, so the timer stays in sight anywhere in the app. Null with no workout open.
     */
    val workoutBar: StateFlow<WorkoutBarUi?> = combine(
        workoutRepository.observeInProgressSession().flatMapLatest { session ->
            if (session == null) flowOf(null) else routineRepository.observeRoutine(session.routineId).map { session to it?.routine?.name.orEmpty() }
        },
        flow {
            restTimer.awaitRestored()
            emitAll(restTimer.state)
        },
        secondTicker(clock),
    ) { open, rest, now ->
        open?.let { (session, name) ->
            WorkoutBarUi(
                routineName = name,
                elapsedSeconds = ((now - session.startedAt) / 1000).coerceAtLeast(0),
                rest = inlineRest(rest, now),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * The theme chosen in Settings. Null until it has been read, so the activity can draw
     * nothing (the window background) instead of a frame in the wrong theme.
     */
    val themeMode: StateFlow<ThemeMode?> = settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val shares = Channel<String>(Channel.BUFFERED)

    /**
     * Ids of shared links the app was opened with (task 23): an App Link, the web page's
     * button, or text shared to the app. The shell opens the import screen for each.
     */
    val incomingShares: Flow<String> = shares.receiveAsFlow()

    fun openShare(shareId: String) {
        shares.trySend(shareId)
    }

    /** The launch check runs once per activity, not again after a rotation. */
    private var resumeChecked = false

    /**
     * The screens to reopen at launch so a workout survives a restart (see [resumeScreens]).
     * Empty after the first call.
     */
    suspend fun screensToResume(): List<NavKey> {
        if (resumeChecked) return emptyList()
        resumeChecked = true
        val inProgress = workoutRepository.observeInProgressSession().first() != null
        return resumeScreens(inProgress)
    }

    /**
     * START in the bottom bar: the same as Home's START. Opens the next routine (or the
     * workout in progress) through [onStarted]; on a rest day or with no program there is
     * nothing to start, so [onNothingToStart] shows Home, where the rest day can be marked done.
     */
    fun start(onStarted: () -> Unit, onNothingToStart: () -> Unit) {
        viewModelScope.launch {
            if (workoutRepository.startNextWorkout() != null) onStarted() else onNothingToStart()
        }
    }
}
