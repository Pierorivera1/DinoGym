package io.github.pierorivera1.dinogym.domain.rules

import io.github.pierorivera1.dinogym.domain.model.SetEntry
import io.github.pierorivera1.dinogym.domain.model.SetValues
import org.junit.Assert.assertEquals
import org.junit.Test

class PreFillTest {

    private fun set(index: Int, reps: Int, weightKg: Double? = null) = SetEntry(
        id = "s$index",
        sessionId = "session",
        exerciseId = "dips",
        setIndex = index,
        reps = reps,
        weightKg = weightKg,
        note = null,
    )

    /** The values only, with nothing logged today unless [today] is given. */
    private fun valuesFor(setIndex: Int, last: List<SetEntry>, targetRepMin: Int, today: List<SetEntry> = emptyList()) =
        PreFill.valuesFor(setIndex, last, today, targetRepMin).values

    private fun sourceFor(setIndex: Int, last: List<SetEntry>, today: List<SetEntry>) =
        PreFill.valuesFor(setIndex, last, today, targetRepMin = 6).source

    @Test
    fun noHistoryUsesTheRoutineTargetAndNoWeight() {
        assertEquals(SetValues(12, null), valuesFor(1, emptyList(), targetRepMin = 12))
    }

    @Test
    fun setKComesFromSetKOfTheLastSession() {
        val last = listOf(set(1, 13), set(2, 11, 5.0), set(3, 10))
        assertEquals(SetValues(13, null), valuesFor(1, last, targetRepMin = 12))
        assertEquals(SetValues(11, 5.0), valuesFor(2, last, targetRepMin = 12))
        assertEquals(SetValues(10, null), valuesFor(3, last, targetRepMin = 12))
    }

    @Test
    fun moreSetsThanLastTimeRepeatsTheLastSet() {
        val last = listOf(set(1, 13), set(2, 11))
        assertEquals(SetValues(11, null), valuesFor(3, last, targetRepMin = 12))
        assertEquals(SetValues(11, null), valuesFor(5, last, targetRepMin = 12))
    }

    @Test
    fun orderOfTheInputDoesNotMatter() {
        val last = listOf(set(2, 11), set(1, 13))
        assertEquals(SetValues(13, null), valuesFor(1, last, targetRepMin = 12))
        assertEquals(SetValues(11, null), valuesFor(4, last, targetRepMin = 12))
    }

    @Test
    fun withNoHistoryTheNextSetCopiesTheSetLoggedToday() {
        // First time on an exercise: set 1 climbed to 60 kg × 8, so set 2 must not reset to 0 kg × 6.
        val today = listOf(set(1, 8, 60.0))
        assertEquals(SetValues(8, 60.0), valuesFor(2, emptyList(), targetRepMin = 6, today = today))
        assertEquals(PreFill.Source.EARLIER_SET, sourceFor(2, emptyList(), today))
    }

    @Test
    fun withNoHistoryAndNothingLoggedTheTargetIsUsed() {
        assertEquals(PreFill.Source.TARGET, sourceFor(1, emptyList(), emptyList()))
    }

    @Test
    fun sameWeightAsLastTimeKeepsLastSessionsSetK() {
        // Last time 60 × 8, 8, 7. Today set 1 at 60 × 9: set 2 still follows last time (60 × 8).
        val last = listOf(set(1, 8, 60.0), set(2, 8, 60.0), set(3, 7, 60.0))
        val today = listOf(set(1, 9, 60.0))
        assertEquals(SetValues(8, 60.0), valuesFor(2, last, targetRepMin = 6, today = today))
        assertEquals(PreFill.Source.LAST_SESSION, sourceFor(2, last, today))
    }

    @Test
    fun aWeightChangedTodayCarriesToTheNextSet() {
        // Double progression: last time 60 × 10, 10. Today the weight went up and reps restart at 6.
        val last = listOf(set(1, 10, 60.0), set(2, 10, 60.0))
        val today = listOf(set(1, 6, 62.5))
        assertEquals(SetValues(6, 62.5), valuesFor(2, last, targetRepMin = 6, today = today))
        assertEquals(PreFill.Source.EARLIER_SET, sourceFor(2, last, today))
    }

    @Test
    fun theComparisonUsesLastTimesSetAtTheSamePosition() {
        // Last time dropped the weight on set 2; today set 2 did the same, so set 3 follows last time.
        val last = listOf(set(1, 8, 60.0), set(2, 8, 55.0), set(3, 9, 55.0))
        val today = listOf(set(1, 8, 60.0), set(2, 8, 55.0))
        assertEquals(SetValues(9, 55.0), valuesFor(3, last, targetRepMin = 6, today = today))
    }

    @Test
    fun aMissingWeightCountsAsZero() {
        // Bodyweight in a Gym program: logged 0 kg today, no weight last time. Not a change.
        val last = listOf(set(1, 12), set(2, 10))
        val today = listOf(set(1, 12, 0.0))
        assertEquals(SetValues(10, null), valuesFor(2, last, targetRepMin = 6, today = today))
    }

    @Test
    fun theLatestSetBeforeIsCopiedWhateverTheOrder() {
        val today = listOf(set(2, 7, 40.0), set(1, 8, 40.0))
        assertEquals(SetValues(7, 40.0), valuesFor(3, emptyList(), targetRepMin = 6, today = today))
    }
}
