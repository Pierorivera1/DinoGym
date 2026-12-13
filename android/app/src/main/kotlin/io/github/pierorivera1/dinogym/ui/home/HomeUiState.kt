package io.github.pierorivera1.dinogym.ui.home

import io.github.pierorivera1.dinogym.data.repository.ProgramWithCycle
import io.github.pierorivera1.dinogym.data.repository.RoutineDetail
import io.github.pierorivera1.dinogym.data.repository.SessionListItem
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.domain.model.Session
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Everything Home shows. Built by [HomeStateMapper]; the screen only formats it. */
data class HomeUiState(
    val today: LocalDate,
    val isLoading: Boolean = false,
    /** Null when no program is active: Home shows its empty state. */
    val program: HomeProgram? = null,
    val lastWorkout: LastWorkout? = null,
    /** Workouts, sets and time since Monday, for the THIS WEEK panels. */
    val week: WeekStats = WeekStats(),
)

/** The week from Monday to today: finished workouts, their sets and the minutes trained. */
data class WeekStats(val workouts: Int = 0, val sets: Int = 0, val minutes: Long = 0)

/** The active program, its cycle and what comes next. */
data class HomeProgram(
    val id: String,
    val name: String,
    /** 1-based number of the next step, for "MY PROGRAM · 1 OF 6". */
    val stepNumber: Int,
    val stepCount: Int,
    val cycle: List<CycleCell>,
    val next: HomeNext,
)

/** One step of the cycle strip. A null [routineName] is a rest day. Tapping one makes it today's step. */
data class CycleCell(val routineName: String?, val isCurrent: Boolean)

/** What the Up next card shows. */
sealed interface HomeNext {
    /** A routine to start, or to resume when [inProgress]. */
    data class Workout(
        val routineId: String,
        val routineName: String,
        val exercises: List<HomeExerciseRow>,
        val inProgress: Boolean,
    ) : HomeNext {
        /** Sets to log: show-only items are never logged, so they do not count. */
        val totalSets: Int get() = exercises.filter { it.kind != ExerciseKind.SHOW_ONLY }.sumOf { it.sets }
    }

    /**
     * A rest day. [followingRoutine] is the routine after it, if any, and [followingExercises]
     * its exercises, previewed on the rest day card.
     */
    data class RestDay(
        val followingRoutine: String?,
        val followingExercises: List<HomeExerciseRow> = emptyList(),
    ) : HomeNext

    /** The program has no steps. */
    data object EmptyCycle : HomeNext
}

/** One line of the Up next card. [template] is set for template exercises. */
data class HomeExerciseRow(
    val name: String,
    val kind: ExerciseKind,
    val sets: Int,
    val repMin: Int,
    val repMax: Int,
    val template: String?,
)

/** The last finished workout. Reminders use it to stay quiet on a day already trained. */
data class LastWorkout(val routineName: String, val date: LocalDate, val sessionId: String)

/**
 * Turns the repositories' data into [HomeUiState]. A plain function, so it is unit-tested.
 */
object HomeStateMapper {

    fun map(
        today: LocalDate,
        zone: ZoneId,
        program: ProgramWithCycle?,
        inProgress: Session?,
        lastFinished: SessionListItem?,
        routine: RoutineDetail?,
    ): HomeUiState {
        val lastWorkout = lastFinished?.let {
            LastWorkout(it.routineName, Instant.ofEpochMilli(it.session.startedAt).atZone(zone).toLocalDate(), it.session.id)
        }
        if (program == null) return HomeUiState(today = today, lastWorkout = lastWorkout)

        val nextIndex = program.nextIndex
        val cycle = program.cycle.mapIndexed { index, info -> CycleCell(info.routineName, index == nextIndex) }
        val step = program.nextStep
        val next: HomeNext = when {
            // A workout in progress wins: Home offers to resume it.
            routine != null && (inProgress != null || step?.step?.routineId == routine.routine.id) -> HomeNext.Workout(
                routineId = routine.routine.id,
                routineName = routine.routine.name,
                exercises = rowsOf(routine),
                inProgress = inProgress != null,
            )
            step == null -> HomeNext.EmptyCycle
            step.step.isRestDay -> {
                val following = program.cycle.getOrNull((nextIndex + 1) % program.cycle.size)
                HomeNext.RestDay(
                    followingRoutine = following?.routineName,
                    followingExercises = routine
                        ?.takeIf { following?.step?.routineId == it.routine.id }
                        ?.let(::rowsOf)
                        .orEmpty(),
                )
            }
            // The routine of the next step is still loading (or was deleted).
            else -> HomeNext.EmptyCycle
        }
        return HomeUiState(
            today = today,
            program = HomeProgram(
                id = program.program.id,
                name = program.program.name,
                stepNumber = nextIndex + 1,
                stepCount = program.cycle.size,
                cycle = cycle,
                next = next,
            ),
            lastWorkout = lastWorkout,
        )
    }

    private fun rowsOf(routine: RoutineDetail): List<HomeExerciseRow> = routine.items.map {
        HomeExerciseRow(
            name = it.exercise.name,
            kind = it.exercise.kind,
            sets = it.routineExercise.sets,
            repMin = it.routineExercise.repMin,
            repMax = it.routineExercise.repMax,
            template = it.exercise.template,
        )
    }

    /** The week from Monday to [today] in [zone], from the finished sessions. */
    fun weekStats(finished: List<SessionListItem>, today: LocalDate, zone: ZoneId): WeekStats {
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val week = finished.filter {
            val day = Instant.ofEpochMilli(it.session.startedAt).atZone(zone).toLocalDate()
            !day.isBefore(weekStart) && !day.isAfter(today)
        }
        val millis = week.sumOf { item -> item.session.endedAt?.let { (it - item.session.startedAt).coerceAtLeast(0) } ?: 0L }
        return WeekStats(workouts = week.size, sets = week.sumOf { it.setCount }, minutes = millis / 60_000)
    }
}
