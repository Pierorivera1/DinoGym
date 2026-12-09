package io.github.pierorivera1.dinogym.ui.workout

import io.github.pierorivera1.dinogym.data.repository.ActiveWorkout
import io.github.pierorivera1.dinogym.data.repository.ExerciseSets
import io.github.pierorivera1.dinogym.data.repository.SessionDetail
import io.github.pierorivera1.dinogym.data.repository.WorkoutExercise
import io.github.pierorivera1.dinogym.domain.model.Exercise
import io.github.pierorivera1.dinogym.domain.model.ExerciseIcon
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.domain.model.ProgramType
import io.github.pierorivera1.dinogym.domain.model.Routine
import io.github.pierorivera1.dinogym.domain.model.RoutineExercise
import io.github.pierorivera1.dinogym.domain.model.Session
import io.github.pierorivera1.dinogym.domain.model.SetEntry
import io.github.pierorivera1.dinogym.ui.stats.EditingSet
import io.github.pierorivera1.dinogym.ui.stats.SessionDetailMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/** Each exercise's weight step and the card's hint, in the workout and in Stats (decision 130). */
class WeightEntryStateTest {

    private val bench = Exercise("bench", "Bench press", ExerciseIcon.entries.first(), ExerciseKind.REPS, null, weightEnabled = false, archived = false)

    private fun workout(type: ProgramType) = ActiveWorkout(
        session = Session("today", "push", "program", startedAt = 0, endedAt = null, currentPosition = 0),
        routine = Routine("push", "Push"),
        programType = type,
        exercises = listOf(
            WorkoutExercise(
                routineExercise = RoutineExercise("re", "push", "bench", 0, sets = 3, repMin = 6, repMax = 10, restSeconds = 120),
                exercise = bench,
                loggedSets = emptyList(),
                lastSessionSets = emptyList(),
                setOneHistory = emptyList(),
            ),
        ),
    )

    private fun map(type: ProgramType, steps: Map<String, Double>, hint: Boolean) =
        WorkoutStateMapper.map(workout(type), 0, null, "", WorkoutSheet.None, steps, hint).exercise!!

    @Test
    fun theCardUsesTheExercisesStep() {
        assertEquals(2.5, map(ProgramType.GYM, emptyMap(), hint = false).weightStepKg, 0.0)
        assertEquals(1.25, map(ProgramType.GYM, mapOf("bench" to 1.25), hint = false).weightStepKg, 0.0)
        assertEquals(2.5, map(ProgramType.GYM, mapOf("rows" to 5.0), hint = false).weightStepKg, 0.0)
    }

    @Test
    fun theHintShowsOnlyWithAWeightField() {
        assertTrue(map(ProgramType.GYM, emptyMap(), hint = true).showsWeightHint)
        assertFalse(map(ProgramType.GYM, emptyMap(), hint = false).showsWeightHint)
        // A bodyweight exercise in a Calisthenics program has no KG row, so nothing to tap.
        assertFalse(map(ProgramType.CALISTHENICS, emptyMap(), hint = true).showsWeightHint)
    }

    @Test
    fun aPastSetStepsByItsExercisesStep() {
        val detail = SessionDetail(
            session = Session("s", "r", "p", 0, 60_000, 0),
            routineName = "Push",
            exercises = listOf(ExerciseSets(bench, listOf(SetEntry("b1", "s", "bench", 1, 8, 60.0, null)))),
            programType = ProgramType.GYM,
        )
        val exercise = SessionDetailMapper.map(detail, emptySet(), ZoneId.of("UTC"), mapOf("bench" to 2.0)).exercises.single()
        assertEquals(2.0, exercise.weightStepKg, 0.0)

        val editing = EditingSet("b1", "bench", 1, 1, reps = 8, weightKg = 60.0, weightStepKg = exercise.weightStepKg)
        assertEquals(62.0, editing.stepWeight(1).weightKg!!, 0.0)
        assertEquals(56.0, editing.stepWeight(-2).weightKg!!, 0.0)
        // The default step, as before.
        assertEquals(62.5, editing.copy(weightStepKg = 2.5).stepWeight(1).weightKg!!, 0.0)
        // A set without weight still stays without weight at 0 (decision 128).
        assertNull(EditingSet("x", "bench", 1, 1, reps = 8, weightKg = null, showsWeight = true, weightStepKg = 2.0).stepWeight(-1).weightKg)
    }
}
