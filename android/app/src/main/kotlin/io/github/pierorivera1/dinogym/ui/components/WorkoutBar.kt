package io.github.pierorivera1.dinogym.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pierorivera1.dinogym.R
import io.github.pierorivera1.dinogym.ui.theme.ArtPixel
import io.github.pierorivera1.dinogym.ui.theme.DinoTheme
import io.github.pierorivera1.dinogym.ui.workout.InlineRestUi
import io.github.pierorivera1.dinogym.ui.workout.WorkoutFormat

/** The open workout, for the bar above the tabs. [rest] is set while a rest runs. */
data class WorkoutBarUi(
    val routineName: String,
    val elapsedSeconds: Long,
    val rest: InlineRestUi?,
)

/**
 * The workout bar (decision 133): sits on top of the bottom bar while a workout is open, so
 * the rest countdown stays in sight on Home, Programs, Stats and Exercises. During a rest it
 * shows the countdown big and the exercise it leads to; otherwise the routine and elapsed
 * time. Tapping it goes back to the workout.
 */
@Composable
fun WorkoutBar(state: WorkoutBarUi, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = DinoTheme.colors
    val resume = stringResource(R.string.workout_bar_resume)
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.surface2)
            .drawBehind { drawRect(colors.outline, Offset.Zero, Size(size.width, ArtPixel.toPx())) }
            .clickable(role = Role.Button, onClickLabel = resume, onClick = onOpen)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val rest = state.rest
        if (rest != null) {
            val timeStyle = DinoTheme.type.numberXl.copy(fontSize = 40.sp, lineHeight = 40.sp)
            Text(
                WorkoutFormat.countdown(rest.remainingSeconds),
                style = timeStyle,
                color = colors.outline,
                maxLines = 1,
                softWrap = false,
                autoSize = shrinkToFit(timeStyle, min = 24.sp),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                if (rest != null) rest.nextName else state.routineName.uppercase(),
                style = if (rest != null) DinoTheme.type.body.copy(fontSize = 16.sp) else DinoTheme.type.button,
                color = colors.outline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (rest != null) {
                    "${state.routineName.uppercase()} · ${WorkoutFormat.clock(state.elapsedSeconds)}"
                } else {
                    WorkoutFormat.clock(state.elapsedSeconds)
                },
                style = DinoTheme.type.body.copy(fontSize = 13.sp, lineHeight = 16.sp),
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        PixelIcon(R.drawable.ic_px_start, colors.action, size = 24.dp)
    }
}
