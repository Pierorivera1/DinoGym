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
import io.github.pierorivera1.dinogym.domain.model.SetValues
import io.github.pierorivera1.dinogym.domain.rules.PreFill
import org.junit.Assert.assertEquals
import org.junit.Test

/** The active set card's values after a set is logged (decision 124). Plain JVM tests. */
class WorkoutStateMapperTest {

    private fun set(index: Int, reps: Int, weightKg: Double?, session: String = "today") =
        SetEntry("$session-$index", session, "bench", index, reps, weightKg, note = null)

    private fun workout(logged: List<SetEntry>, last: List<SetEntry>, type: ProgramType = ProgramType.GYM): ActiveWorkout {
        val exercise = WorkoutExercise(
            routineExercise = RoutineExercise("re", "push", "bench", 0, sets = 3, repMin = 6, repMax = 10, restSeconds = 120),
            exercise = Exercise("bench", "Bench press", ExerciseIcon.entries.first(), ExerciseKind.REPS, null, weightEnabled = false, archived = false),
            loggedSets = logged,
            lastSessionSets = last,
            setOneHistory = emptyList(),
        )
        return ActiveWorkout(
            session = Session("today", "push", "program", startedAt = 0, endedAt = null, currentPosition = 0),
            routine = Routine("push", "Push"),
            programType = type,
            exercises = listOf(exercise),
        )
    }

    @Test
    fun `first time on an exercise, set 2 starts from set 1 instead of 0 kg`() {
        val state = WorkoutStateMapper.map(workout(logged = listOf(set(1, 8, 60.0)), last = emptyList()), 0, null, "", WorkoutSheet.None)
        val exercise = state.exercise!!
        assertEquals(2, exercise.nextSetIndex)
        assertEquals(8, exercise.reps)
        assertEquals(60.0, exercise.weightKg)
        assertEquals(PreFill.Source.EARLIER_SET, exercise.preFillSource)
    }

    @Test
    fun `a weight raised today carries over, an unchanged one follows last time`() {
        val last = listOf(set(1, 10, 60.0, "old"), set(2, 9, 60.0, "old"), set(3, 8, 60.0, "old"))

        val raised = WorkoutStateMapper.map(workout(listOf(set(1, 6, 62.5)), last), 0, null, "", WorkoutSheet.None).exercise!!
        assertEquals(6 to 62.5, raised.reps to raised.weightKg)

        val same = WorkoutStateMapper.map(workout(listOf(set(1, 10, 60.0)), last), 0, null, "", WorkoutSheet.None).exercise!!
        assertEquals(9 to 60.0, same.reps to same.weightKg)
        assertEquals(PreFill.Source.LAST_SESSION, same.preFillSource)
        assertEquals(listOf(SetValues(10, 60.0), SetValues(9, 60.0), SetValues(8, 60.0)), same.lastTime)
    }

    @Test
    fun `a hidden weight field stays null when copying the set before`() {
        val state = WorkoutStateMapper.map(
            workout(logged = listOf(set(1, 12, null)), last = emptyList(), type = ProgramType.CALISTHENICS),
            0, null, "", WorkoutSheet.None,
        ).exercise!!
        assertEquals(12 to null, state.reps to state.weightKg)
    }
}
