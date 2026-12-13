package io.github.pierorivera1.dinogym.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pierorivera1.dinogym.R
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.ui.components.CycleStrip
import io.github.pierorivera1.dinogym.ui.components.CycleStripItem
import io.github.pierorivera1.dinogym.ui.components.PixelIcon
import io.github.pierorivera1.dinogym.ui.components.PrimaryButton
import io.github.pierorivera1.dinogym.ui.components.RaisedBox
import io.github.pierorivera1.dinogym.ui.components.SecondaryButton
import io.github.pierorivera1.dinogym.ui.components.dottedTopLine
import io.github.pierorivera1.dinogym.ui.theme.DinoTheme
import io.github.pierorivera1.dinogym.ui.theme.SteppedShape
import io.github.pierorivera1.dinogym.ui.theme.raised
import io.github.pierorivera1.dinogym.ui.theme.steppedBorder
import io.github.pierorivera1.dinogym.ui.workout.StatPanel
import io.github.pierorivera1.dinogym.ui.workout.WorkoutFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Home (mock `Home.dc.html`, reordered in decision 133): header with the date and the Settings
 * gear; the cycle strip first, so it never moves when the card below changes height, where
 * tapping a step makes it today's; the Up next card (routine, exercises, START and SKIP, or the
 * rest day with a preview of what follows); THIS WEEK. Stateless: it draws [state] and reports taps. The bottom bar belongs to the app shell.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onStart: () -> Unit,
    onSkip: () -> Unit,
    onRestDone: () -> Unit,
    onEditRoutine: (routineId: String) -> Unit,
    onOpenSettings: () -> Unit,
    onPickStep: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DinoTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(shortDate(state.today, locale), onOpenSettings)
        if (state.isLoading) return@Column

        val program = state.program
        if (program != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // The program label keeps a 12dp gap and wraps within what is left, so a large font never
                // runs the two labels together (decision 127).
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SmallLabel(stringResource(R.string.label_cycle))
                    SmallLabel(
                        stringResource(R.string.home_program_step, program.name.uppercase(), program.stepNumber, program.stepCount),
                        modifier = Modifier.weight(1f, fill = false).padding(start = 12.dp),
                    )
                }
                // A workout in progress keeps its routine: the strip only shows the cycle then.
                val canPick = (program.next as? HomeNext.Workout)?.inProgress != true
                CycleStrip(cycleItems(program), onItemClick = if (canPick) onPickStep else null)
            }
            UpNext(program, onStart, onSkip, onRestDone, onEditRoutine)
            ThisWeek(state.week)
        } else {
            Text(
                stringResource(R.string.home_no_program_title),
                style = DinoTheme.type.title.copy(fontSize = 32.sp, lineHeight = 36.sp),
                color = colors.muted,
            )
            Text(stringResource(R.string.home_bubble_no_program), style = DinoTheme.type.body, color = colors.muted)
        }
    }
}

@Composable
private fun Header(date: String, onOpenSettings: () -> Unit) {
    val colors = DinoTheme.colors
    val settings = stringResource(R.string.cd_settings)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.home_title),
            style = DinoTheme.type.title.copy(fontSize = 26.sp, lineHeight = 30.sp),
            color = colors.outline,
            modifier = Modifier.semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(date, style = DinoTheme.type.body.copy(fontSize = 14.sp), color = colors.muted)
            RaisedBox(
                onClick = onOpenSettings,
                fill = colors.surface,
                border = colors.action,
                modifier = Modifier.size(48.dp).semantics { contentDescription = settings },
            ) {
                PixelIcon(R.drawable.ic_px_gear, colors.action, size = 24.dp)
            }
        }
    }
}

@Composable
private fun UpNext(
    program: HomeProgram,
    onStart: () -> Unit,
    onSkip: () -> Unit,
    onRestDone: () -> Unit,
    onEditRoutine: (String) -> Unit,
) {
    val colors = DinoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallLabel(stringResource(R.string.label_up_next))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(SteppedShape)
                .background(colors.surface)
                .raised(colors, pressed = false)
                .steppedBorder(colors.outline)
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val next = program.next) {
                is HomeNext.Workout -> WorkoutCard(next, onStart, onSkip, onEditRoutine)
                is HomeNext.RestDay -> RestDayCard(next, onRestDone)
                HomeNext.EmptyCycle -> Text(
                    stringResource(R.string.home_bubble_empty_cycle),
                    style = DinoTheme.type.body,
                    color = colors.muted,
                )
            }
        }
    }
}

@Composable
private fun WorkoutCard(
    next: HomeNext.Workout,
    onStart: () -> Unit,
    onSkip: () -> Unit,
    onEditRoutine: (String) -> Unit,
) {
    val colors = DinoTheme.colors
    val editDescription = stringResource(R.string.cd_edit_routine, next.routineName)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            CardTitle(next.routineName.uppercase())
            Text(
                stringResource(
                    R.string.home_meta,
                    pluralStringResource(R.plurals.home_exercise_count, next.exercises.size, next.exercises.size),
                    pluralStringResource(R.plurals.home_set_count, next.totalSets, next.totalSets),
                ),
                style = DinoTheme.type.body.copy(fontSize = 14.sp),
                color = colors.muted,
            )
        }
        Box(
            Modifier
                .size(48.dp)
                .clip(SteppedShape)
                .background(colors.surface2)
                .steppedBorder(colors.outline)
                .clickable(role = Role.Button) { onEditRoutine(next.routineId) }
                .semantics { contentDescription = editDescription },
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(R.drawable.ic_px_edit, colors.outline)
        }
    }
    ExerciseRows(next.exercises, colors.outline)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val name = next.routineName.uppercase()
        PrimaryButton(
            text = stringResource(if (next.inProgress) R.string.home_resume else R.string.home_start, name),
            onClick = onStart,
            icon = R.drawable.ic_px_start,
            modifier = Modifier.weight(1f),
        )
        if (!next.inProgress) {
            SecondaryButton(stringResource(R.string.action_skip), onSkip, Modifier.width(104.dp))
        }
    }
}

/** One dotted row per exercise: name on the left, `sets × reps` (or "not logged") on the right. */
@Composable
private fun ExerciseRows(rows: List<HomeExerciseRow>, nameColor: Color) {
    val colors = DinoTheme.colors
    Column {
        rows.forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    // A floor, not a fixed height: a large system font makes the row taller (decision 127).
                    .heightIn(min = 30.dp)
                    .dottedTopLine(colors.surface2),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    row.name,
                    style = DinoTheme.type.body.copy(fontSize = 15.sp, lineHeight = 20.sp),
                    color = nameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (row.kind == ExerciseKind.SHOW_ONLY) {
                        stringResource(R.string.home_show_only)
                    } else {
                        WorkoutFormat.setsTimesReps(row.sets, row.repMin, row.repMax)
                    },
                    style = DinoTheme.type.button.copy(fontSize = 15.sp, lineHeight = 18.sp),
                    color = colors.muted,
                )
            }
        }
    }
}

/**
 * The rest day: what to do today (recover, or tap the cycle to train anyway), a preview of the
 * routine after it so the day can be planned, and REST DONE (decision 133).
 */
@Composable
private fun RestDayCard(next: HomeNext.RestDay, onRestDone: () -> Unit) {
    val colors = DinoTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CardTitle(stringResource(R.string.home_rest_title))
            Text(
                stringResource(R.string.home_rest_hint),
                style = DinoTheme.type.body.copy(fontSize = 14.sp, lineHeight = 19.sp),
                color = colors.muted,
            )
        }
        PixelIcon(R.drawable.ic_px_zzz, colors.muted, size = 40.dp)
    }
    if (next.followingRoutine != null) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallLabel(stringResource(R.string.home_rest_after, next.followingRoutine.uppercase()))
            // Muted: a preview, not today's plan.
            ExerciseRows(next.followingExercises, colors.muted)
        }
    }
    PrimaryButton(
        text = stringResource(R.string.home_rest_done),
        onClick = onRestDone,
        icon = R.drawable.ic_px_check,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** THIS WEEK: workouts, sets and time trained since Monday, so Home is useful on every day. */
@Composable
private fun ThisWeek(week: WeekStats) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallLabel(stringResource(R.string.home_this_week))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPanel(stringResource(R.string.home_week_workouts), week.workouts.toString(), Modifier.weight(1f))
            StatPanel(stringResource(R.string.label_sets), week.sets.toString(), Modifier.weight(1f))
            StatPanel(stringResource(R.string.label_time), WorkoutFormat.hoursMinutes(week.minutes), Modifier.weight(1f))
        }
    }
}

@Composable
private fun CardTitle(text: String) {
    Text(
        text,
        style = DinoTheme.type.title.copy(fontSize = 40.sp, lineHeight = 40.sp),
        color = DinoTheme.colors.outline,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun SmallLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = DinoTheme.type.label.copy(fontSize = 13.sp, lineHeight = 16.sp), color = DinoTheme.colors.muted, modifier = modifier)
}

@Composable
private fun cycleItems(program: HomeProgram): List<CycleStripItem> {
    val rest = stringResource(R.string.home_cycle_rest)
    val restDescription = stringResource(R.string.cd_cycle_rest)
    return program.cycle.map { cell ->
        CycleStripItem(
            label = cell.routineName?.uppercase() ?: rest,
            description = cell.routineName ?: restDescription,
            isRest = cell.routineName == null,
            isCurrent = cell.isCurrent,
        )
    }
}

/** "Mon 16 Nov" / "lun 16 nov", from the phone's language. */
internal fun shortDate(date: LocalDate, locale: Locale): String =
    DateTimeFormatter.ofPattern("EEE d MMM", locale).format(date).replace(".", "")
