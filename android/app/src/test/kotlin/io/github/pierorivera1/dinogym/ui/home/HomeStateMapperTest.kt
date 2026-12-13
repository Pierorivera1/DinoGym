package io.github.pierorivera1.dinogym.ui.home

import io.github.pierorivera1.dinogym.data.repository.CycleStepInfo
import io.github.pierorivera1.dinogym.data.repository.ProgramWithCycle
import io.github.pierorivera1.dinogym.data.repository.RoutineDetail
import io.github.pierorivera1.dinogym.data.repository.RoutineItem
import io.github.pierorivera1.dinogym.data.repository.SessionListItem
import io.github.pierorivera1.dinogym.domain.model.CycleStep
import io.github.pierorivera1.dinogym.domain.model.Exercise
import io.github.pierorivera1.dinogym.domain.model.ExerciseIcon
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.domain.model.Program
import io.github.pierorivera1.dinogym.domain.model.ProgramType
import io.github.pierorivera1.dinogym.domain.model.Routine
import io.github.pierorivera1.dinogym.domain.model.RoutineExercise
import io.github.pierorivera1.dinogym.domain.model.Session
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class HomeStateMapperTest {

    private val today = LocalDate.of(2026, 11, 16)

    private fun program(currentStep: Int) = ProgramWithCycle(
        program = Program("p", "My program", ProgramType.CALISTHENICS, currentStep, isActive = true),
        cycle = listOf("pull" to "Pull", null to null, "upper" to "Upper").mapIndexed { i, (id, name) ->
            CycleStepInfo(CycleStep("s$i", "p", i, id), name)
        },
    )

    private fun exercise(id: String, kind: ExerciseKind) = Exercise(id, id, ExerciseIcon.GENERIC, kind, null, false, false)

    private val pull = RoutineDetail(
        routine = Routine("pull", "Pull"),
        items = listOf(
            RoutineItem(RoutineExercise("r1", "pull", "lever", 0, 2, 4, 4, 150), exercise("lever", ExerciseKind.TEMPLATE)),
            RoutineItem(RoutineExercise("r2", "pull", "pullup", 1, 2, 6, 6, 150), exercise("pullup", ExerciseKind.REPS)),
            RoutineItem(RoutineExercise("r3", "pull", "rope", 2, 1, 0, 0, 0), exercise("rope", ExerciseKind.SHOW_ONLY)),
        ),
    )

    @Test
    fun `next routine lists exercises, and counts sets without show-only`() {
        val state = HomeStateMapper.map(today, ZoneOffset.UTC, program(0), null, null, pull)
        val next = state.program!!.next as HomeNext.Workout
        assertEquals(3, next.exercises.size)
        assertEquals(4, next.totalSets)
        assertEquals(false, next.inProgress)
        assertEquals(listOf(true, false, false), state.program!!.cycle.map { it.isCurrent })
    }

    @Test
    fun `rest day names the routine after it`() {
        val state = HomeStateMapper.map(today, ZoneOffset.UTC, program(1), null, null, null)
        assertEquals(HomeNext.RestDay("Upper"), state.program!!.next)
        assertEquals(2, state.program!!.stepNumber)
    }

    @Test
    fun `a workout in progress is offered to resume`() {
        val session = Session("s", "pull", "p", startedAt = 0, endedAt = null, currentPosition = 1)
        val state = HomeStateMapper.map(today, ZoneOffset.UTC, program(0), session, null, pull)
        assertTrue((state.program!!.next as HomeNext.Workout).inProgress)
    }

    @Test
    fun `the last workout carries its date, for reminders`() {
        val last = SessionListItem(Session("s9", "pull", "p", startedAt = 0, endedAt = 60_000, currentPosition = 0), "Pull", 6)
        val state = HomeStateMapper.map(today, ZoneOffset.UTC, null, null, last, null)
        assertEquals(LastWorkout("Pull", LocalDate.of(1970, 1, 1), "s9"), state.lastWorkout)
    }

    @Test
    fun `no active program gives the empty state`() {
        assertNull(HomeStateMapper.map(today, ZoneOffset.UTC, null, null, null, null).program)
    }

    @Test
    fun `a rest day previews the routine after it`() {
        val upper = RoutineDetail(
            routine = Routine("upper", "Upper"),
            items = listOf(RoutineItem(RoutineExercise("u1", "upper", "pullup", 0, 3, 8, 8, 120), exercise("pullup", ExerciseKind.REPS))),
        )
        val next = HomeStateMapper.map(today, ZoneOffset.UTC, program(1), null, null, upper).program!!.next as HomeNext.RestDay
        assertEquals("Upper", next.followingRoutine)
        assertEquals(listOf("pullup"), next.followingExercises.map { it.name })
    }

    @Test
    fun `this week counts workouts, sets and minutes since Monday`() {
        fun item(day: LocalDate, minutes: Long, sets: Int): SessionListItem {
            val start = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            return SessionListItem(Session("s$day", "pull", "p", start, start + minutes * 60_000, 0), "Pull", sets)
        }
        // Today is Monday 16 Nov: Sunday the 15th belongs to last week.
        val week = HomeStateMapper.weekStats(
            listOf(item(today, 50, 12), item(today.minusDays(1), 60, 20)),
            today,
            ZoneOffset.UTC,
        )
        assertEquals(WeekStats(workouts = 1, sets = 12, minutes = 50), week)
    }
}
