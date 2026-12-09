package io.github.pierorivera1.dinogym.ui.components

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Holding − or + (decision 130): nothing for 400 ms, then a step every 100 ms until released. */
class HoldRepeatTest {

    private fun stepsAfter(heldMs: Long): Int {
        var steps = 0
        runTest {
            val hold = launch { HoldRepeat.repeatWhileHeld { steps++ } }
            advanceTimeBy(heldMs)
            runCurrent()
            hold.cancel()
        }
        return steps
    }

    @Test
    fun aShortPressDoesNotRepeat() {
        assertEquals(0, stepsAfter(150))
        assertEquals(0, stepsAfter(399))
    }

    @Test
    fun aHoldStepsAt400MsAndThenEvery100Ms() {
        assertEquals(1, stepsAfter(400))
        assertEquals(1, stepsAfter(499))
        assertEquals(2, stepsAfter(500))
        // 2 s held: 400 ms wait, then 17 steps (at 400, 500, … 2000).
        assertEquals(17, stepsAfter(2_000))
    }

    @Test
    fun releasingStopsIt() {
        var steps = 0
        runTest {
            val hold = launch { HoldRepeat.repeatWhileHeld { steps++ } }
            advanceTimeBy(650)
            runCurrent()
            hold.cancel()
            advanceTimeBy(5_000)
        }
        assertEquals(3, steps)
    }
}
