package io.github.pierorivera1.dinogym.domain.rules

import io.github.pierorivera1.dinogym.domain.model.ProgramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightFieldTest {

    @Test
    fun gymAlwaysShowsTheWeightField() {
        assertTrue(WeightField.isShown(ProgramType.GYM, exerciseWeightEnabled = false))
        assertTrue(WeightField.isShown(ProgramType.GYM, exerciseWeightEnabled = true))
    }

    @Test
    fun calisthenicsShowsItOnlyWhenTheExerciseHasItOn() {
        assertFalse(WeightField.isShown(ProgramType.CALISTHENICS, exerciseWeightEnabled = false))
        assertTrue(WeightField.isShown(ProgramType.CALISTHENICS, exerciseWeightEnabled = true))
    }

    @Test
    fun aSetLoggedWithoutWeightStaysWithoutWeightAtZero() {
        assertNull(WeightField.edited(logged = null, stepper = 0.0))
        assertEquals(2.5, WeightField.edited(logged = null, stepper = 2.5)!!, 0.0)
    }

    @Test
    fun aSetWithAWeightKeepsWhatTheStepperSays() {
        assertEquals(0.0, WeightField.edited(logged = 5.0, stepper = 0.0)!!, 0.0)
        assertEquals(0.0, WeightField.edited(logged = 0.0, stepper = 0.0)!!, 0.0)
        assertEquals(62.5, WeightField.edited(logged = 60.0, stepper = 62.5)!!, 0.0)
    }
}
