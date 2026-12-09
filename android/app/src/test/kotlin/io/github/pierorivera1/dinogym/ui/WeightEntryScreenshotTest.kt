package io.github.pierorivera1.dinogym.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.pierorivera1.dinogym.domain.model.ExerciseIcon
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.domain.model.SetValues
import io.github.pierorivera1.dinogym.domain.rules.PreFill
import io.github.pierorivera1.dinogym.ui.theme.DinoTheme
import io.github.pierorivera1.dinogym.ui.theme.ThemeMode
import io.github.pierorivera1.dinogym.ui.workout.ActiveExerciseUi
import io.github.pierorivera1.dinogym.ui.workout.DoneSetUi
import io.github.pierorivera1.dinogym.ui.workout.NextExerciseUi
import io.github.pierorivera1.dinogym.ui.workout.WorkoutActions
import io.github.pierorivera1.dinogym.ui.workout.WorkoutScreen
import io.github.pierorivera1.dinogym.ui.workout.WorkoutSheet
import io.github.pierorivera1.dinogym.ui.workout.WorkoutUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The weight entry of `WeightEntry.dc.html` (decision 130): the set card with the tappable
 * weight and the hint, and the weight sheet, in Night/English and Day/Spanish at the mock's
 * size, plus a 360dp phone in Spanish at a 150% font. The software keyboard is not drawn.
 * Output: app/build/outputs/roborazzi/weight_*.png. Nothing is compared automatically.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-w390dp-h844dp-420dpi", application = android.app.Application::class)
class WeightEntryScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun cardNightEnglish() = capture("weight_card_en_night", ThemeMode.NIGHT) { Workout(state(spanish = false)) }

    @Test
    @Config(qualifiers = SPANISH)
    fun cardDaySpanish() = capture("weight_card_es_day", ThemeMode.DAY) { Workout(state(spanish = true)) }

    @Test
    fun sheetNightEnglish() = capture("weight_sheet_en_night", ThemeMode.NIGHT) { Workout(state(spanish = false).withSheet(false)) }

    @Test
    @Config(qualifiers = SPANISH)
    fun sheetDaySpanish() = capture("weight_sheet_es_day", ThemeMode.DAY) { Workout(state(spanish = true).withSheet(true)) }

    @Test
    @Config(qualifiers = SMALL_SPANISH)
    fun cardSmallLargeFont() {
        RuntimeEnvironment.setFontScale(1.5f)
        capture("weight_card_es_day_small_font150", ThemeMode.DAY) { Workout(state(spanish = true)) }
    }

    @Test
    @Config(qualifiers = SMALL_SPANISH)
    fun sheetSmallLargeFont() {
        RuntimeEnvironment.setFontScale(1.5f)
        capture("weight_sheet_es_day_small_font150", ThemeMode.DAY) { Workout(state(spanish = true).withSheet(true)) }
    }

    @Composable
    private fun Workout(state: WorkoutUiState) = WorkoutScreen(state, WorkoutActions.None)

    private fun WorkoutUiState.withSheet(spanish: Boolean) =
        copy(sheet = WorkoutSheet.Weight(2, if (spanish) "Press de banca" else "Bench press", 65.0, 2.5))

    /** Bench press, set 2 of 3, as in the mock. */
    private fun state(spanish: Boolean) = WorkoutUiState(
        isLoading = false,
        routineName = "Push",
        elapsedSeconds = 6 * 60 + 12,
        position = 0,
        exerciseCount = 5,
        exercise = ActiveExerciseUi(
            name = if (spanish) "Press de banca" else "Bench press",
            icon = ExerciseIcon.entries.first(),
            kind = ExerciseKind.REPS,
            template = null,
            sets = 3,
            repMin = 6,
            repMax = 10,
            restSeconds = 150,
            lastTime = listOf(SetValues(10, 60.0), SetValues(9, 60.0), SetValues(8, 60.0)),
            doneSets = listOf(DoneSetUi("s1", 1, 6, 62.5, isNewBest = true)),
            nextSetIndex = 2,
            reps = 6,
            weightKg = 62.5,
            preFillSource = PreFill.Source.EARLIER_SET,
            note = "",
            weightStepKg = 2.5,
            showsWeightHint = true,
        ),
        next = NextExerciseUi(if (spanish) "Press inclinado con mancuernas" else "Incline dumbbell press", 3, 8, 12, ExerciseKind.REPS),
        loggedSetCount = 1,
    )

    private fun capture(name: String, mode: ThemeMode, content: @Composable () -> Unit) {
        compose.setContent { DinoTheme(mode) { content() } }
        compose.mainClock.advanceTimeBy(10_000)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private companion object {
        const val SPANISH = "es-w390dp-h844dp-420dpi"
        const val SMALL_SPANISH = "es-w360dp-h640dp-420dpi"
    }
}
