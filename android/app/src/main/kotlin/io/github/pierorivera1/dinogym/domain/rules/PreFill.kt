package io.github.pierorivera1.dinogym.domain.rules

import io.github.pierorivera1.dinogym.domain.model.SetEntry
import io.github.pierorivera1.dinogym.domain.model.SetValues

/**
 * The numbers pre-filled for a set (decision 28: the app repeats the last session,
 * it never suggests a progression; decision 124: today's changes carry to the next set).
 *
 * The history comes from the last finished session of the *same routine* that has
 * this exercise, because one exercise can have different targets in two routines
 * (dips are 12 × 3 in Push but 11 × 2 in Upper).
 */
object PreFill {

    /** Where the pre-filled numbers came from, for the line under the set card. */
    enum class Source {
        /** Set k of the last session (or its last set). */
        LAST_SESSION,

        /** The set logged just before, in this workout. */
        EARLIER_SET,

        /** The routine's target: no history and nothing logged today. */
        TARGET,
    }

    data class Result(val values: SetValues, val source: Source)

    /**
     * Values for set [setIndex] (1-based).
     *
     * - [lastSessionSets]: this exercise's sets from that last session, any order.
     *   Set k of the last session is used when it exists; if that session had fewer
     *   sets, its last set is repeated.
     * - [todaySets]: this exercise's sets already logged in this workout, any order.
     *   The set before [setIndex] is copied instead of the history when there is no
     *   history, or when its weight differs from the weight the last session used at
     *   that point (the user moved the weight today, so the old numbers no longer fit).
     * - With neither, the reps are the routine's [targetRepMin] and the weight is empty.
     *
     * A missing weight counts as 0 kg when comparing, as in [SetOneBests].
     */
    fun valuesFor(
        setIndex: Int,
        lastSessionSets: List<SetEntry>,
        todaySets: List<SetEntry>,
        targetRepMin: Int,
    ): Result {
        val history = fromHistory(setIndex, lastSessionSets)
        val earlier = todaySets.filter { it.setIndex < setIndex }.maxByOrNull { it.setIndex }
        return when {
            earlier == null && history == null -> Result(SetValues(targetRepMin, null), Source.TARGET)
            earlier == null -> Result(history!!.values(), Source.LAST_SESSION)
            history == null -> Result(earlier.values(), Source.EARLIER_SET)
            weightChanged(earlier, fromHistory(earlier.setIndex, lastSessionSets)) ->
                Result(earlier.values(), Source.EARLIER_SET)
            else -> Result(history.values(), Source.LAST_SESSION)
        }
    }

    private fun fromHistory(setIndex: Int, lastSessionSets: List<SetEntry>): SetEntry? {
        val sorted = lastSessionSets.sortedBy { it.setIndex }
        return sorted.firstOrNull { it.setIndex == setIndex } ?: sorted.lastOrNull()
    }

    private fun weightChanged(today: SetEntry, then: SetEntry?): Boolean =
        (today.weightKg ?: 0.0) != (then?.weightKg ?: 0.0)

    private fun SetEntry.values() = SetValues(reps = reps, weightKg = weightKg)
}
