package io.github.pierorivera1.dinogym.ui.stats

import io.github.pierorivera1.dinogym.data.repository.ExerciseSets
import io.github.pierorivera1.dinogym.data.repository.SessionDetail
import io.github.pierorivera1.dinogym.domain.model.Exercise
import io.github.pierorivera1.dinogym.domain.model.ExerciseIcon
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.domain.model.ProgramType
import io.github.pierorivera1.dinogym.domain.model.Session
import io.github.pierorivera1.dinogym.domain.model.SetEntry
import io.github.pierorivera1.dinogym.ui.workout.WorkoutSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/** Adding a weight to a set logged without one, in Stats and in the workout (decision 128). */
class SessionDetailEditTest {

    private fun exercise(id: String, weightEnabled: Boolean) =
        Exercise(id, id, ExerciseIcon.GENERIC, ExerciseKind.REPS, null, weightEnabled, archived = false)

    private fun set(exerciseId: String, weightKg: Double?) =
        SetEntry("$exerciseId-1", "s", exerciseId, 1, 8, weightKg, null)

    private fun detail(programType: ProgramType?) = SessionDetail(
        session = Session("s", "r", "p", 0, 60_000, 0),
        routineName = "Push",
        exercises = listOf(
            ExerciseSets(exercise("dips", weightEnabled = false), listOf(set("dips", null))),
            ExerciseSets(exercise("weighted-dips", weightEnabled = true), listOf(set("weighted-dips", null))),
        ),
        programType = programType,
    )

    private fun showsWeight(programType: ProgramType?) =
        SessionDetailMapper.map(detail(programType), emptySet(), ZoneId.of("UTC")).exercises.map { it.showsWeight }

    @Test
    fun theWeightFieldFollowsTheProgramAndTheExercise() {
        assertEquals(listOf(true, true), showsWeight(ProgramType.GYM))
        assertEquals(listOf(false, true), showsWeight(ProgramType.CALISTHENICS))
        // A deleted program counts as Calisthenics, as in the workout.
        assertEquals(listOf(false, true), showsWeight(null))
    }

    private fun editing(weightKg: Double?, showsWeight: Boolean) =
        EditingSet("a", "dips", setIndex = 1, setCount = 2, reps = 8, weightKg = weightKg, showsWeight = showsWeight)

    @Test
    fun aSetWithoutWeightGetsOneFromZero() {
        val start = editing(null, showsWeight = true)
        assertTrue(start.hasWeightStepper)
        assertEquals(2.5, start.stepWeight(1).weightKg!!, 0.0)
        // − at 0, or back down to 0, leaves it without weight: never "0 kg".
        assertNull(start.stepWeight(-1).weightKg)
        assertNull(start.stepWeight(1).stepWeight(-1).weightKg)
    }

    @Test
    fun aSetWithAWeightStepsAsBefore() {
        val start = editing(5.0, showsWeight = true)
        assertEquals(7.5, start.stepWeight(1).weightKg!!, 0.0)
        assertEquals(0.0, start.stepWeight(-2).weightKg!!, 0.0)
        assertEquals(0.0, start.stepWeight(-3).weightKg!!, 0.0)
    }

    @Test
    fun noWeightFieldMeansNoKgStepper() {
        val start = editing(null, showsWeight = false)
        assertFalse(start.hasWeightStepper)
        assertEquals(start, start.stepWeight(1))
        // A set that has a weight keeps its stepper even if the field is now off.
        assertTrue(editing(10.0, showsWeight = false).hasWeightStepper)
    }

    @Test
    fun theWorkoutEditSheetShowsTheKgStepperTheSameWay() {
        assertTrue(WorkoutSheet.EditSet("a", 1, 8, weightKg = null, showsWeight = true).hasWeightStepper)
        assertFalse(WorkoutSheet.EditSet("a", 1, 8, weightKg = null, showsWeight = false).hasWeightStepper)
        assertTrue(WorkoutSheet.EditSet("a", 1, 8, weightKg = 20.0).hasWeightStepper)
    }
}
