package io.github.pierorivera1.dinogym.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pierorivera1.dinogym.R
import io.github.pierorivera1.dinogym.data.repository.ActiveWorkout
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.ui.components.Cursor
import io.github.pierorivera1.dinogym.ui.components.PixelIcon
import io.github.pierorivera1.dinogym.ui.components.StatBar
import io.github.pierorivera1.dinogym.ui.components.Tag
import io.github.pierorivera1.dinogym.ui.components.TagStyle
import io.github.pierorivera1.dinogym.ui.components.WindowSheet
import io.github.pierorivera1.dinogym.ui.theme.DinoTheme
import io.github.pierorivera1.dinogym.ui.theme.SteppedShape
import io.github.pierorivera1.dinogym.ui.theme.steppedBorder

/** One exercise in the exercise list sheet and one block of the EXERCISE bar. */
data class ExerciseRowUi(
    /** 0-based position in the routine. */
    val position: Int,
    val name: String,
    val status: ExerciseStatus,
    val logged: Int,
    val target: Int,
    /** Show-only exercises have no sets to count, so the row shows no `n/N`. */
    val showOnly: Boolean = false,
)

/** Builds the exercise list from the workout. A plain function, so it is unit-tested. */
object ExerciseListMapper {
    fun rows(workout: ActiveWorkout): List<ExerciseRowUi> {
        val progress = WorkoutStateMapper.progressOf(workout)
        val statuses = WorkoutRules.statuses(workout.session.currentPosition, progress)
        return workout.exercises.mapIndexed { i, ex ->
            ExerciseRowUi(
                position = i,
                name = ex.exercise.name,
                status = statuses[i],
                logged = ex.loggedSets.size,
                target = ex.routineExercise.sets,
                showOnly = ex.exercise.kind == ExerciseKind.SHOW_ONLY,
            )
        }
    }
}

/**
 * `EXERCISES · PULL` (mock `WorkoutFixes.dc.html`): every exercise of the routine, done ones
 * with a check and `3/3`, the current one in the selected style with the cursor, skipped ones
 * tagged SKIPPED, the rest numbered. Tapping one goes to it ([onGoTo]).
 */
@Composable
fun ExerciseListSheet(
    routineName: String,
    rows: List<ExerciseRowUi>,
    onGoTo: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val colors = DinoTheme.colors
    WindowSheet(
        title = stringResource(R.string.workout_list_title, routineName.uppercase()),
        onClose = onClose,
        closeDescription = stringResource(R.string.cd_close),
    ) {
        Text(
            stringResource(R.string.workout_list_help),
            style = DinoTheme.type.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
            color = colors.muted,
        )
        // A long routine scrolls inside the sheet instead of pushing its title off the screen.
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            rows.forEach { row -> ExerciseListRow(row, onClick = { onGoTo(row.position) }) }
        }
    }
}

@Composable
private fun ExerciseListRow(row: ExerciseRowUi, onClick: () -> Unit) {
    val colors = DinoTheme.colors
    val current = row.status == ExerciseStatus.CURRENT
    val background = if (current) colors.selBg else colors.surface
    val text = if (current) colors.selText else colors.outline
    val border = when (row.status) {
        ExerciseStatus.CURRENT -> colors.selBorder
        ExerciseStatus.DONE -> colors.success
        else -> colors.surface2
    }
    val state = when (row.status) {
        ExerciseStatus.DONE -> stringResource(R.string.cd_exercise_done)
        ExerciseStatus.CURRENT -> stringResource(R.string.cd_exercise_current)
        ExerciseStatus.SKIPPED, ExerciseStatus.UPCOMING -> null
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(SteppedShape)
            .background(background)
            .steppedBorder(border)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                if (current) selected = true
                if (state != null) stateDescription = state
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            when (row.status) {
                ExerciseStatus.DONE -> PixelIcon(R.drawable.ic_px_check, colors.success, size = 24.dp)
                ExerciseStatus.CURRENT -> Cursor(scale = 3)
                ExerciseStatus.SKIPPED, ExerciseStatus.UPCOMING -> Text(
                    (row.position + 1).toString(),
                    style = DinoTheme.type.button.copy(fontSize = 16.sp, lineHeight = 18.sp),
                    color = colors.muted,
                )
            }
        }
        Text(
            row.name,
            style = DinoTheme.type.body.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
            color = text,
            modifier = Modifier.weight(1f),
        )
        if (row.status == ExerciseStatus.SKIPPED) {
            Tag(stringResource(R.string.workout_list_skipped), style = TagStyle.Outlined, color = colors.action)
        }
        if (!row.showOnly) {
            Text(
                "${row.logged}/${row.target}",
                style = DinoTheme.type.button.copy(fontSize = 17.sp, lineHeight = 20.sp),
                color = text,
            )
        }
    }
}

/**
 * The `EXERCISE n/N` bar as a button that opens the exercise list, with the list icon at the
 * end. Done exercises are filled, the current one is `select`, and skipped or upcoming ones
 * stay empty, so a skip shows as a gap.
 */
@Composable
internal fun ExerciseBarButton(state: WorkoutUiState, onClick: () -> Unit) {
    val colors = DinoTheme.colors
    val shown = (state.position + 1).coerceAtMost(state.exerciseCount)
    val description = stringResource(R.string.cd_exercise_list, shown, state.exerciseCount)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val statuses = state.exercises.map { it.status }
        StatBar(
            label = stringResource(R.string.label_exercise),
            total = state.exerciseCount,
            filled = state.position,
            value = "$shown/${state.exerciseCount}",
            markCurrent = true,
            isFilled = if (statuses.size == state.exerciseCount) {
                { i -> statuses[i] == ExerciseStatus.DONE }
            } else {
                null
            },
            description = description,
            modifier = Modifier.weight(1f),
        )
        PixelIcon(R.drawable.ic_px_list, colors.action, size = 24.dp)
    }
}
