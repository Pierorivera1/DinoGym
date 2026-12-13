package io.github.pierorivera1.dinogym.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.pierorivera1.dinogym.data.repository.HistoryRepository
import io.github.pierorivera1.dinogym.data.repository.ProgramRepository
import io.github.pierorivera1.dinogym.data.repository.RoutineRepository
import io.github.pierorivera1.dinogym.data.repository.WorkoutRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * Home's state: the active program, the next step of its cycle (or the workout in progress)
 * and the next routine's exercises. Actions start the workout, skip the step, mark a rest
 * day done, or pick any step of the cycle as today's.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val programRepository: ProgramRepository,
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository,
    historyRepository: HistoryRepository,
    private val clock: Clock,
) : ViewModel() {

    private val zone: ZoneId get() = ZoneId.systemDefault()

    private fun today(): LocalDate = Instant.ofEpochMilli(clock.millis()).atZone(zone).toLocalDate()

    val state: StateFlow<HomeUiState> = combine(
        programRepository.observeActiveProgram(),
        workoutRepository.observeInProgressSession(),
        historyRepository.observeFinishedSessions(),
    ) { program, inProgress, finished -> Triple(program, inProgress, finished) }
        .flatMapLatest { (program, inProgress, finished) ->
            // The routine to list: the one in progress, else the next step's; on a rest day,
            // the routine after it, for the rest day card's preview.
            val routineId = inProgress?.routineId ?: program?.nextStep?.step?.routineId ?: program?.let { p ->
                p.cycle.getOrNull((p.nextIndex + 1) % p.cycle.size.coerceAtLeast(1))?.step?.routineId
            }
            val today = today()
            val week = HomeStateMapper.weekStats(finished, today, zone)
            val last = finished.firstOrNull()
            if (routineId == null) {
                flowOf(HomeStateMapper.map(today, zone, program, inProgress, last, null).copy(week = week))
            } else {
                routineRepository.observeRoutine(routineId).map { routine ->
                    HomeStateMapper.map(today, zone, program, inProgress, last, routine).copy(week = week)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState(today(), isLoading = true))

    /** START (or RESUME): opens the next routine's workout, then calls [onStarted]. */
    fun start(onStarted: () -> Unit) {
        viewModelScope.launch {
            if (workoutRepository.startNextWorkout() != null) onStarted()
        }
    }

    /**
     * Tapping a box of the cycle strip: that step becomes today's, so any routine can be
     * trained on any day. Ignored while a workout is in progress (finish or end it first).
     */
    fun pickStep(index: Int) {
        val current = state.value
        val programId = current.program?.id ?: return
        if ((current.program.next as? HomeNext.Workout)?.inProgress == true) return
        viewModelScope.launch { programRepository.moveToStep(programId, index) }
    }

    /** SKIP a routine, or REST DONE on a rest day: both move the cycle on (decision 29). */
    fun advance() {
        val programId = state.value.program?.id ?: return
        viewModelScope.launch { programRepository.advanceCycle(programId) }
    }
}
