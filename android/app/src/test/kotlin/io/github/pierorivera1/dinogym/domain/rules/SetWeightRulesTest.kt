package io.github.pierorivera1.dinogym.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The typed set weight and its step (decision 130). */
class SetWeightRulesTest {

    @Test
    fun aWeightIsTypedWithAPointOrAComma() {
        assertEquals(62.5, SetWeightRules.parseKg("62.5")!!, 0.0)
        assertEquals(62.5, SetWeightRules.parseKg(" 62,5 ")!!, 0.0)
        assertEquals(61.25, SetWeightRules.parseKg("61,25")!!, 0.0)
        assertEquals(65.0, SetWeightRules.parseKg("65")!!, 0.0)
    }

    @Test
    fun theRangeIsZeroToFiveHundred() {
        assertEquals(0.0, SetWeightRules.parseKg("0")!!, 0.0)
        assertEquals(500.0, SetWeightRules.parseKg("500")!!, 0.0)
        assertNull(SetWeightRules.parseKg("500.5"))
        assertNull(SetWeightRules.parseKg("-1"))
    }

    @Test
    fun anythingElseIsRejected() {
        listOf("", " ", ",", "6..5", "6,5,5", "abc", "NaN", "Infinity").forEach { assertNull(it, SetWeightRules.parseKg(it)) }
    }

    @Test
    fun twoDecimalsAreKept() {
        assertEquals(62.33, SetWeightRules.parseKg("62.333")!!, 0.0)
        // 62.3 + 2.5 is 64.80000000000001 in floating point; the nudge rounds it.
        assertEquals(64.8, SetWeightRules.nudge(62.3, 1, 2.5), 0.0)
    }

    @Test
    fun aNudgeMovesByTheStepAndStaysInRange() {
        assertEquals(61.25, SetWeightRules.nudge(60.0, 1, 1.25), 0.0)
        assertEquals(58.0, SetWeightRules.nudge(60.0, -1, 2.0), 0.0)
        assertEquals(0.0, SetWeightRules.nudge(1.0, -1, 2.5), 0.0)
        assertEquals(500.0, SetWeightRules.nudge(499.0, 1, 5.0), 0.0)
    }

    @Test
    fun aStepThatIsNotAChoiceFallsBackToTheDefault() {
        assertEquals(2.5, SetWeightRules.stepOrDefault(null), 0.0)
        assertEquals(2.5, SetWeightRules.stepOrDefault(3.0), 0.0)
        assertEquals(1.25, SetWeightRules.stepOrDefault(1.25), 0.0)
    }

    @Test
    fun bodyWeightStillReadsTheSameWay() {
        assertEquals(78.3, BodyWeightRules.parseKg("78,3")!!, 0.0)
        assertNull(BodyWeightRules.parseKg("NaN"))
        assertNull(parseDecimal("1e999"))
    }
}
