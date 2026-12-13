package io.github.pierorivera1.dinogym.ui.workout

import io.github.pierorivera1.dinogym.domain.model.SetValues
import io.github.pierorivera1.dinogym.timer.RestTimerState
import io.github.pierorivera1.dinogym.ui.navigation.WorkoutRoute
import io.github.pierorivera1.dinogym.ui.navigation.resumeScreens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

/** The workout flow's small rules and formats: plain JVM tests. */
class WorkoutRulesTest {

    private fun p(logged: Int, target: Int = 2, showOnly: Boolean = false) = ExerciseProgress(logged, target, showOnly)

    @Test
    fun `logging a set before the last stays on the exercise`() {
        assertEquals(2, WorkoutRules.afterLog(position = 2, progress = listOf(p(2), p(2), p(1), p(0))))
    }

    @Test
    fun `logging the last set moves to the next exercise`() {
        assertEquals(3, WorkoutRules.afterLog(position = 2, progress = listOf(p(2), p(2), p(2), p(0))))
    }

    @Test
    fun `logging the last set of the last exercise stays there instead of finishing`() {
        val progress = listOf(p(2), p(2), p(2))
        assertEquals(2, WorkoutRules.afterLog(position = 2, progress = progress))
        assertEquals(true, WorkoutRules.isComplete(2, progress))
        assertNull(WorkoutRules.nextUnfinished(2, progress))
        assertEquals(false, WorkoutRules.restsAfterLog(2, 2, progress))
    }

    @Test
    fun `completing an exercise skips over later ones already done`() {
        // Went back to exercise 1 (skipped); 2 is done, 3 is not.
        assertEquals(3, WorkoutRules.afterLog(position = 1, progress = listOf(p(2), p(2), p(2), p(0))))
        // Nothing left after it: stay, for FINISH WORKOUT.
        assertEquals(1, WorkoutRules.afterLog(position = 1, progress = listOf(p(2), p(2), p(2))))
    }

    @Test
    fun `a set past the target stays on the exercise without a rest`() {
        val progress = listOf(p(3), p(0))
        assertEquals(0, WorkoutRules.afterLog(position = 0, progress = progress))
        assertEquals(false, WorkoutRules.restsAfterLog(0, 0, progress))
    }

    @Test
    fun `a rest starts when there is a next set`() {
        assertEquals(true, WorkoutRules.restsAfterLog(0, 0, listOf(p(1), p(0))))
        assertEquals(true, WorkoutRules.restsAfterLog(0, 1, listOf(p(2), p(0))))
    }

    @Test
    fun `skipping goes to the next exercise, and past the last one instead of finishing`() {
        assertEquals(1, WorkoutRules.moveOn(position = 0, progress = listOf(p(0), p(0), p(0))))
        assertEquals(3, WorkoutRules.moveOn(position = 2, progress = listOf(p(2), p(0), p(1))))
        assertEquals(3, WorkoutRules.moveOn(position = 1, progress = listOf(p(2), p(0), p(2))))
    }

    @Test
    fun `statuses mark done, current, skipped and upcoming`() {
        val statuses = WorkoutRules.statuses(position = 2, progress = listOf(p(3, 3), p(2), p(1), p(0), p(0, 3), p(0)))
        assertEquals(
            listOf(ExerciseStatus.DONE, ExerciseStatus.DONE, ExerciseStatus.CURRENT, ExerciseStatus.UPCOMING, ExerciseStatus.UPCOMING, ExerciseStatus.UPCOMING),
            statuses,
        )
        // Back on exercise 2 after logging on 4: exercise 3 was passed, so it is skipped.
        val back = WorkoutRules.statuses(position = 2, progress = listOf(p(2), p(2), p(1), p(0), p(1), p(0)))
        assertEquals(ExerciseStatus.SKIPPED, back[3])
        assertEquals(ExerciseStatus.SKIPPED, back[4])
        assertEquals(ExerciseStatus.UPCOMING, back[5])
    }

    @Test
    fun `before the current exercise, too few sets is skipped and show-only is done`() {
        val statuses = WorkoutRules.statuses(position = 3, progress = listOf(p(0, showOnly = true), p(1), p(2), p(0)))
        assertEquals(listOf(ExerciseStatus.DONE, ExerciseStatus.SKIPPED, ExerciseStatus.DONE, ExerciseStatus.CURRENT), statuses)
        // Past the last exercise there is no current one.
        assertEquals(
            listOf(ExerciseStatus.DONE, ExerciseStatus.SKIPPED),
            WorkoutRules.statuses(position = 2, progress = listOf(p(2), p(0))),
        )
    }

    @Test
    fun `undo of a set past the target brings the extra card back`() {
        assertEquals(true, WorkoutRules.undoNeedsExtraCard(setIndex = 3, targetSets = 2))
        assertEquals(false, WorkoutRules.undoNeedsExtraCard(setIndex = 2, targetSets = 2))
    }

    @Test
    fun `last done set is on this exercise, else the previous one`() {
        assertEquals(2 to 1, WorkoutRules.lastDoneSet(position = 2, loggedCounts = listOf(2, 3, 1, 0)))
        assertEquals(1 to 3, WorkoutRules.lastDoneSet(position = 2, loggedCounts = listOf(2, 3, 0, 0)))
        assertNull(WorkoutRules.lastDoneSet(position = 0, loggedCounts = listOf(0, 0)))
    }

    @Test
    fun `picker splits and joins rest times, rounding to 5 s and capping at 9 00`() {
        assertEquals(2 to 6, WorkoutRules.pickerIndexes(150))
        assertEquals(1 to 6, WorkoutRules.pickerIndexes(92))
        assertEquals(150, WorkoutRules.pickerSeconds(2, 6))
        assertEquals(540, WorkoutRules.pickerSeconds(9, 11))
        assertEquals(9 to 0, WorkoutRules.pickerIndexes(10_000))
    }

    @Test
    fun `formats sets times reps, templates and times`() {
        assertEquals("2 × 6", WorkoutFormat.setsTimesReps(2, 6, 6))
        assertEquals("3 × 6–10", WorkoutFormat.setsTimesReps(3, 6, 10))
        assertEquals("3s + 4 pulls + 3s", WorkoutFormat.template("3s + {n} pulls + 3s", 4))
        assertEquals("2:30", WorkoutFormat.clock(150))
        assertEquals("42:10", WorkoutFormat.clock(2530))
        assertEquals("1:02:05", WorkoutFormat.clock(3725))
        assertEquals("01:48", WorkoutFormat.countdown(108))
        assertEquals("22.5", WorkoutFormat.kg(22.5, Locale.ENGLISH))
        assertEquals("22,5", WorkoutFormat.kg(22.5, Locale.forLanguageTag("es")))
        assertEquals("20", WorkoutFormat.kg(20.0, Locale.ENGLISH))
    }

    @Test
    fun `summary delta text`() {
        assertEquals("=", deltaText(0))
        assertEquals("▲ +1", deltaText(1))
        assertEquals("−2", deltaText(-2))
        assertEquals("–", deltaText(null))
    }

    @Test
    fun `launch reopens the workout in progress`() {
        assertEquals(emptyList<Any>(), resumeScreens(workoutInProgress = false))
        assertEquals(listOf(WorkoutRoute), resumeScreens(workoutInProgress = true))
    }

    @Test
    fun `last time shows reps, and the weight once when every set used it`() {
        val en = Locale.ENGLISH
        assertEquals("6 · 6", WorkoutFormat.lastTime(listOf(SetValues(6, null), SetValues(6, null)), en))
        assertEquals("6 · 6", WorkoutFormat.lastTime(listOf(SetValues(6, 0.0), SetValues(6, 0.0)), en))
        assertEquals("60 kg × 8 · 8 · 7", WorkoutFormat.lastTime(listOf(SetValues(8, 60.0), SetValues(8, 60.0), SetValues(7, 60.0)), en))
        assertEquals(
            "60 kg × 8 · 62.5 kg × 6 · 5",
            WorkoutFormat.lastTime(listOf(SetValues(8, 60.0), SetValues(6, 62.5), SetValues(5, null)), en),
        )
        assertEquals("22,5 kg × 10", WorkoutFormat.lastTime(listOf(SetValues(10, 22.5)), Locale.forLanguageTag("es")))
    }

    @Test
    fun `the rest box shows a running rest and hides at 0 00`() {
        val rest = RestTimerState(endsAtMillis = 90_000, totalSeconds = 120, nextLabel = "")
        assertNull(inlineRest(null, 0))
        assertEquals(InlineRestUi(remainingSeconds = 60, totalSeconds = 120), inlineRest(rest, 30_000))
        assertNull(inlineRest(rest, 90_000))
    }
}
