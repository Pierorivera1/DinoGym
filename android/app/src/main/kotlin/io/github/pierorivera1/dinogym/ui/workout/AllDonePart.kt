package io.github.pierorivera1.dinogym.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pierorivera1.dinogym.R
import io.github.pierorivera1.dinogym.ui.components.PrimaryButton
import io.github.pierorivera1.dinogym.ui.components.SecondaryButton
import io.github.pierorivera1.dinogym.ui.components.dottedBorder
import io.github.pierorivera1.dinogym.ui.theme.DinoTheme
import io.github.pierorivera1.dinogym.ui.theme.SteppedShape
import io.github.pierorivera1.dinogym.ui.theme.steppedBorder

/**
 * In place of the set card when the exercise has all its sets (mock `WorkoutFixes.dc.html`):
 * a dotted box "ALL 2 SETS DONE" with ONE MORE SET ([onOneMore]: the card comes back for a
 * set past the target). The screen draws the done sets above it.
 */
@Composable
internal fun AllDoneBox(sets: Int, onOneMore: () -> Unit) {
    DottedBox(pluralStringResource(R.plurals.workout_all_done, sets, sets)) {
        SecondaryButton(
            stringResource(R.string.action_one_more_set),
            onOneMore,
            Modifier.fillMaxWidth().height(52.dp),
            icon = R.drawable.ic_px_plus,
        )
    }
}

/** Past the last exercise (after SKIP or DONE on it): "END OF THE ROUTINE". */
@Composable
internal fun RoutineEndBox() {
    DottedBox(stringResource(R.string.workout_routine_end)) {}
}

@Composable
private fun DottedBox(title: String, content: @Composable () -> Unit) {
    val colors = DinoTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .dottedBorder(colors.muted)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            title,
            style = DinoTheme.type.title.copy(fontSize = 18.sp, lineHeight = 22.sp),
            color = colors.outline,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

/** "1 exercise skipped: Reverse curl" with GO TO IT, which goes to the first one. */
@Composable
internal fun SkippedNote(skipped: List<ExerciseRowUi>, onGoTo: (Int) -> Unit) {
    if (skipped.isEmpty()) return
    val colors = DinoTheme.colors
    val first = skipped.first()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(SteppedShape)
            .background(colors.surface)
            .steppedBorder(colors.action)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            pluralStringResource(R.plurals.workout_skipped_note, skipped.size, skipped.size, skipped.joinToString(", ") { it.name }),
            style = DinoTheme.type.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
            color = colors.outline,
            modifier = Modifier.weight(1f),
        )
        val goTo = stringResource(R.string.cd_go_to_exercise, first.name)
        SecondaryButton(
            stringResource(R.string.action_go_to_it),
            { onGoTo(first.position) },
            Modifier.heightIn(max = 48.dp).semantics { contentDescription = goTo },
        )
    }
}

/** FINISH WORKOUT, or NEXT EXERCISE while a later exercise is not done. */
@Composable
internal fun AllDoneAction(nextUnfinished: Int?, onNext: () -> Unit, onFinish: () -> Unit) {
    if (nextUnfinished != null) {
        PrimaryButton(
            stringResource(R.string.action_next_exercise),
            onNext,
            Modifier.fillMaxWidth().height(64.dp),
            icon = R.drawable.ic_px_skip,
        )
    } else {
        PrimaryButton(
            stringResource(R.string.action_finish_workout),
            onFinish,
            Modifier.fillMaxWidth().height(64.dp),
            icon = R.drawable.ic_px_check,
        )
    }
}
