package io.github.pierorivera1.dinogym.ui.workout

import io.github.pierorivera1.dinogym.data.repository.ActiveWorkout
import io.github.pierorivera1.dinogym.data.repository.WorkoutExercise
import io.github.pierorivera1.dinogym.domain.model.Exercise
import io.github.pierorivera1.dinogym.domain.model.ExerciseIcon
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.domain.model.ProgramType
import io.github.pierorivera1.dinogym.domain.model.Routine
import io.github.pierorivera1.dinogym.domain.model.RoutineExercise
import io.github.pierorivera1.dinogym.domain.model.Session
import io.github.pierorivera1.dinogym.domain.model.SetEntry
import io.github.pierorivera1.dinogym.timer.RestTimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The exercise list, the all-done state and the rest's "set n of x done" (decision 131). Plain JVM tests. */
class ExerciseListMapperTest {

    /** Exercises "e0".."eN" with [logged] sets each and [targets] sets planned. */
    private fun workout(position: Int, logged: List<Int>, targets: List<Int> = logged.map { 2 }, showOnly: Set<Int> = emptySet()) = ActiveWorkout(
        session = Session("s", "pull", "program", startedAt = 0, endedAt = null, currentPosition = position),
        routine = Routine("pull", "Pull"),
        programType = ProgramType.CALISTHENICS,
        exercises = logged.indices.map { i ->
            WorkoutExercise(
                routineExercise = RoutineExercise("re$i", "pull", "e$i", i, sets = targets[i], repMin = 6, repMax = 6, restSeconds = 90),
                exercise = Exercise(
                    "e$i", "Exercise $i", ExerciseIcon.entries.first(),
                    if (i in showOnly) ExerciseKind.SHOW_ONLY else ExerciseKind.REPS, null, weightEnabled = false, archived = false,
                ),
                loggedSets = (1..logged[i]).map { SetEntry("e$i-$it", "s", "e$i", it, 7, null, null) },
                lastSessionSets = emptyList(),
                setOneHistory = emptyList(),
            )
        },
    )

    @Test
    fun `rows carry status and set counts, as in the mock`() {
        // The mock: 3/3, 2/2 done; on 1/2; reverse curl skipped (rows was started later); 0/3 and 0/2 to come.
        val rows = ExerciseListMapper.rows(workout(position = 2, logged = listOf(3, 2, 1, 0, 1, 0), targets = listOf(3, 2, 2, 2, 3, 2)))
        assertEquals(
            listOf(ExerciseStatus.DONE, ExerciseStatus.DONE, ExerciseStatus.CURRENT, ExerciseStatus.SKIPPED, ExerciseStatus.SKIPPED, ExerciseStatus.UPCOMING),
            rows.map { it.status },
        )
        assertEquals(listOf(3 to 3, 2 to 2, 1 to 2, 0 to 2, 1 to 3, 0 to 2), rows.map { it.logged to it.target })
        assertEquals("Exercise 3", rows[3].name)
    }

    @Test
    fun `last exercise done shows all done with finish and the skipped ones`() {
        val state = WorkoutStateMapper.map(workout(position = 2, logged = listOf(2, 0, 2)), 0, null, "", WorkoutSheet.None)
        assertEquals(true, state.isAllDone)
        assertNull(state.nextUnfinished)
        assertEquals(listOf("Exercise 1"), state.skipped.map { it.name })
    }

    @Test
    fun `a completed exercise earlier in the workout offers the next one`() {
        val state = WorkoutStateMapper.map(workout(position = 0, logged = listOf(2, 0, 0)), 0, null, "", WorkoutSheet.None)
        assertEquals(true, state.isAllDone)
        assertEquals(1, state.nextUnfinished)
    }

    @Test
    fun `one more set brings the card back for a set past the target`() {
        val w = workout(position = 0, logged = listOf(2, 0))
        val state = WorkoutStateMapper.map(w, 0, null, "", WorkoutSheet.None, extraSet = ExtraSet("e0", 3))
        assertEquals(false, state.isAllDone)
        assertEquals(3, state.exercise!!.nextSetIndex)
        // An extra-set mark for another set number (already logged) does not count.
        assertEquals(true, WorkoutStateMapper.map(w, 0, null, "", WorkoutSheet.None, extraSet = ExtraSet("e0", 2)).isAllDone)
    }

    @Test
    fun `past the last exercise there is no exercise, only finish`() {
        val state = WorkoutStateMapper.map(workout(position = 2, logged = listOf(2, 1)), 0, null, "", WorkoutSheet.None)
        assertEquals(true, state.isPastEnd)
        assertNull(state.exercise)
        assertEquals(listOf(1), state.skipped.map { it.position })
    }

    @Test
    fun `show-only exercises are done once passed and have no set count`() {
        val rows = ExerciseListMapper.rows(workout(position = 1, logged = listOf(0, 0), showOnly = setOf(0)))
        assertEquals(ExerciseStatus.DONE, rows[0].status)
        assertEquals(true, rows[0].showOnly)
    }

    @Test
    fun `the rest names the set just logged, even after a jump`() {
        // Logged set 2 of exercise 0 after going back to it; the workout moved on to exercise 3.
        val w = workout(position = 3, logged = listOf(2, 2, 2, 0))
        val logged = LoggedSet("s", "e0-2", "e0", "Exercise 0", 2, 2, 7, null, null, positionBefore = 0)
        val rest = RestTimerState(endsAtMillis = 90_000, totalSeconds = 90, nextLabel = "Exercise 3, set 1 of 2")
        val state = RestStateMapper.map(rest, w, 0, showEndSheet = false, ending = false, lastLogged = logged, undo = logged)
        assertEquals(2, state.doneSetIndex)
        assertEquals("Exercise 0", state.doneExerciseName)
        assertEquals(logged, state.undo)
        // Without it (the app was killed), the old guess from the position.
        assertEquals("Exercise 2", RestStateMapper.map(rest, w, 0, false, false).doneExerciseName)
    }
}
