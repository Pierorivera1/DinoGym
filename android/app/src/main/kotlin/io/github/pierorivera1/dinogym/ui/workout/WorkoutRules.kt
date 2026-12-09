package io.github.pierorivera1.dinogym.ui.workout

import io.github.pierorivera1.dinogym.timer.RestCountdown

/** How far one exercise of the workout is, for the moves between exercises and the exercise list. */
data class ExerciseProgress(
    /** Sets logged for it in this workout. */
    val logged: Int,
    /** The routine's number of sets. */
    val target: Int,
    /** A show-only exercise (jump rope): never logged, so it is done once the workout passed it. */
    val showOnly: Boolean = false,
)

/** Where an exercise stands in the exercise list (decision 131). */
enum class ExerciseStatus {
    /** Every set is logged (a show-only exercise: the workout passed it). */
    DONE,

    /** The exercise the workout is on. */
    CURRENT,

    /** Passed with fewer sets than its target: before the current one, or before one with sets logged. */
    SKIPPED,

    /** Not reached yet. */
    UPCOMING,
}

/**
 * The small decisions of the workout flow, kept free of Android so they are unit-tested.
 */
object WorkoutRules {

    /** The rest picker's seconds wheel: 0, 5, … 55. */
    val SECOND_STEPS: List<Int> = (0..55 step 5).toList()

    /** The rest picker's minutes wheel: 0 … 9. */
    val MINUTE_STEPS: List<Int> = (0..9).toList()

    /**
     * Where each exercise stands when the workout is on [position] ([progress].size when it is
     * past the last one). An exercise counts as passed when it is before [position], has sets
     * logged, or is before an exercise with sets logged, so jumping back through the list keeps
     * a skip visible.
     */
    fun statuses(position: Int, progress: List<ExerciseProgress>): List<ExerciseStatus> {
        val lastWithSets = progress.indexOfLast { it.logged > 0 }
        return progress.mapIndexed { i, p ->
            val passed = i < position || i <= lastWithSets
            when {
                i == position -> ExerciseStatus.CURRENT
                p.isComplete(passed) -> ExerciseStatus.DONE
                passed -> ExerciseStatus.SKIPPED
                else -> ExerciseStatus.UPCOMING
            }
        }
    }

    /** All sets logged; a show-only exercise is complete once it was [passed]. */
    private fun ExerciseProgress.isComplete(passed: Boolean): Boolean =
        if (showOnly) passed else logged >= target

    /** True when the exercise at [position] has all its sets: the screen shows "ALL n SETS DONE". */
    fun isComplete(position: Int, progress: List<ExerciseProgress>): Boolean {
        val p = progress.getOrNull(position) ?: return false
        return !p.showOnly && p.logged >= p.target
    }

    /** The first exercise after [position] that is not done, or null when every later one is. */
    fun nextUnfinished(position: Int, progress: List<ExerciseProgress>): Int? {
        val statuses = statuses(position, progress)
        return ((position + 1) until progress.size).firstOrNull { statuses[it] != ExerciseStatus.DONE }
    }

    /**
     * After logging a set at [position]; [progress] already counts it. When that set completes
     * the exercise's target, the workout moves to the next exercise that is not done (the next
     * one, in a workout done in order). Otherwise, or when no later exercise is left, it stays:
     * after the last exercise the screen shows "ALL n SETS DONE" and FINISH WORKOUT instead of
     * finishing by itself (decision 131, which replaces the auto-finish of decision 43).
     * A set past the target (ONE MORE SET) stays on the exercise too.
     */
    fun afterLog(position: Int, progress: List<ExerciseProgress>): Int {
        val p = progress.getOrNull(position) ?: return position
        if (p.logged != p.target) return position
        return nextUnfinished(position, progress) ?: position
    }

    /**
     * SKIP, DONE on a show-only exercise, or NEXT EXERCISE: the next exercise that is not done,
     * or past the last one ([progress].size), where the screen offers FINISH WORKOUT.
     */
    fun moveOn(position: Int, progress: List<ExerciseProgress>): Int =
        nextUnfinished(position, progress) ?: progress.size

    /**
     * Whether a rest starts after a set logged at [position] that moved the workout to [next]:
     * yes when there is a set to rest for (another exercise, or more sets of this one), no when
     * the workout stays on a complete exercise ("ALL n SETS DONE").
     */
    fun restsAfterLog(position: Int, next: Int, progress: List<ExerciseProgress>): Boolean =
        next != position || !isComplete(position, progress)

    /**
     * UNDO of a set logged as set [setIndex] of an exercise with [targetSets]: the card shows
     * that set again, and a set past the target (ONE MORE SET) needs the extra card back.
     */
    fun undoNeedsExtraCard(setIndex: Int, targetSets: Int): Boolean = setIndex > targetSets

    /**
     * The set the rest follows, for "set 1 of pull-ups done": the last set of the exercise
     * the workout is on, or, if it has none yet, the last set of the exercise before it.
     * [loggedCounts] holds the number of logged sets per exercise position.
     * Returns (exercise position, set number), or null when nothing fits.
     */
    fun lastDoneSet(position: Int, loggedCounts: List<Int>): Pair<Int, Int>? {
        val here = loggedCounts.getOrElse(position) { 0 }
        if (here > 0) return position to here
        val before = loggedCounts.getOrElse(position - 1) { 0 }
        return if (position > 0 && before > 0) position - 1 to before else null
    }

    /** Splits a rest length into the picker's wheel indexes (minutes, seconds), rounding to 5 s. */
    fun pickerIndexes(restSeconds: Int): Pair<Int, Int> {
        val rounded = ((restSeconds.coerceIn(0, RestCountdown.MAX_SECONDS) + 2) / 5) * 5
        val clamped = rounded.coerceAtMost(RestCountdown.MAX_SECONDS)
        return clamped / 60 to (clamped % 60) / 5
    }

    /** The rest length the wheels show, capped at 9:00 (9 minutes and any seconds is 9:00). */
    fun pickerSeconds(minuteIndex: Int, secondIndex: Int): Int {
        val minutes = MINUTE_STEPS.getOrElse(minuteIndex) { 0 }
        val seconds = SECOND_STEPS.getOrElse(secondIndex) { 0 }
        return (minutes * 60 + seconds).coerceAtMost(RestCountdown.MAX_SECONDS)
    }
}
