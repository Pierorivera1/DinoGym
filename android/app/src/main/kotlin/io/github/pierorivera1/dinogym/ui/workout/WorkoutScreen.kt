package io.github.pierorivera1.dinogym.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pierorivera1.dinogym.R
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.domain.rules.PreFill
import io.github.pierorivera1.dinogym.ui.components.ActiveSetCard
import io.github.pierorivera1.dinogym.ui.components.PixelIcon
import io.github.pierorivera1.dinogym.ui.components.SecondaryIconButton
import io.github.pierorivera1.dinogym.ui.components.ExerciseTile
import io.github.pierorivera1.dinogym.ui.components.PrimaryButton
import io.github.pierorivera1.dinogym.ui.components.RaisedBox
import io.github.pierorivera1.dinogym.ui.components.SecondaryButton
import io.github.pierorivera1.dinogym.ui.components.SetRow
import io.github.pierorivera1.dinogym.ui.components.Stepper
import io.github.pierorivera1.dinogym.ui.components.dottedBorder
import io.github.pierorivera1.dinogym.ui.components.mutedOnSelected
import io.github.pierorivera1.dinogym.ui.components.shrinkToFit
import io.github.pierorivera1.dinogym.ui.theme.DinoTheme
import io.github.pierorivera1.dinogym.ui.theme.SteppedShape
import io.github.pierorivera1.dinogym.ui.theme.steppedBorder

/**
 * Every tap the active exercise screen reports, grouped so the screen's signature stays short.
 * The entry fills it from [WorkoutViewModel]; screenshot tests pass [WorkoutActions.None].
 */
data class WorkoutActions(
    val onEnd: () -> Unit,
    val onChangeReps: (Int) -> Unit,
    val onChangeWeight: (Double) -> Unit,
    val onLogSet: () -> Unit,
    val onOpenRestPicker: () -> Unit,
    val onOpenNote: () -> Unit,
    val onSkip: () -> Unit,
    val onOpenSet: (String) -> Unit,
    val onCloseSheet: () -> Unit,
    val onSaveRest: (Int) -> Unit,
    val onSaveNote: (String) -> Unit,
    val onSaveSet: (String, Int, Double?) -> Unit,
    val onDeleteSet: (String) -> Unit,
    val onSaveAndFinish: () -> Unit,
    val onDiscard: () -> Unit,
    /** Tapping the weight in the set card opens the weight sheet (decision 130). */
    val onOpenWeight: () -> Unit = {},
    /** DONE in the weight sheet: the weight and the exercise's step. */
    val onSaveWeight: (Double, Double) -> Unit = { _, _ -> },
    // Decision 131: the exercise list, the end of the workout and UNDO after LOG SET.
    val onOpenExerciseList: () -> Unit = {},
    val onGoTo: (Int) -> Unit = {},
    val onOneMoreSet: () -> Unit = {},
    val onNextExercise: () -> Unit = {},
    val onFinishWorkout: () -> Unit = {},
    val onUndo: (String) -> Unit = {},
    val onUndoTimeout: (String) -> Unit = {},
    // The rest box at the bottom: −15s, +15s, SKIP, and tapping the time for the full screen.
    val onRestMinus: () -> Unit = {},
    val onRestPlus: () -> Unit = {},
    val onSkipRest: () -> Unit = {},
    val onOpenRest: () -> Unit = {},
    /** ← in the top bar (and system Back): Home, with the workout still open. */
    val onLeave: () -> Unit = {},
) {
    companion object {
        /** Does nothing: for previews and screenshot tests. */
        val None = WorkoutActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _, _ -> }, {}, {}, {})
    }
}

/**
 * The active exercise (mock `Workout.dc.html`): top bar with ✕, routine and elapsed time;
 * the `EXERCISE n/N` bar; the exercise; done sets; the active set card; LOG SET; rest time,
 * NOTE and SKIP; the next exercise at the bottom, or the rest countdown while one runs. Sheets (rest picker, note, set edit, end)
 * draw over it. Stateless: it draws [state] and reports taps through [actions].
 */
@Composable
fun WorkoutScreen(state: WorkoutUiState, actions: WorkoutActions, modifier: Modifier = Modifier) {
    val colors = DinoTheme.colors
    Box(modifier.fillMaxSize().background(colors.bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            WorkoutTopBar(state.routineName, state.elapsedSeconds, onBack = actions.onLeave, onEnd = actions.onEnd)
            val exercise = state.exercise
            if (state.isLoading || (exercise == null && !state.isPastEnd)) return@Column
            // Decision 131: no auto-finish. A complete exercise, or past the last one, ends in
            // NEXT EXERCISE or FINISH WORKOUT instead of the NEXT box.
            val ending = exercise == null || (state.isAllDone && exercise.kind != ExerciseKind.SHOW_ONLY)

            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ExerciseBarButton(state, actions.onOpenExerciseList)
                if (exercise == null) {
                    RoutineEndBox()
                    SkippedNote(state.skipped, actions.onGoTo)
                    return@Column
                }
                ExerciseHeader(exercise)
                exercise.doneSets.forEach { set -> DoneSet(set, actions.onOpenSet) }
                when {
                    exercise.kind == ExerciseKind.SHOW_ONLY -> ShowOnlyPart(actions)
                    state.isAllDone -> {
                        AllDoneBox(exercise.sets, actions.onOneMoreSet)
                        if (state.nextUnfinished == null) SkippedNote(state.skipped, actions.onGoTo)
                    }
                    else -> ActiveSet(exercise, actions)
                }
            }
            state.undo?.let { set ->
                LoggedSetUndoBar(set, onUndo = { actions.onUndo(set.setId) }, onTimeout = { actions.onUndoTimeout(set.setId) })
            }
            // The rest takes the NEXT box's place while it runs.
            state.rest?.let { RestBox(it, actions) }
            if (ending) {
                AllDoneAction(state.nextUnfinished, actions.onNextExercise, actions.onFinishWorkout)
            } else if (state.rest == null) {
                NextBox(state.next)
            }
        }
        Sheet(state, actions)
    }
}

/**
 * The top bar shared by the active exercise and the rest timer (decision 133): ← goes back to
 * the app with the workout still open; the routine name; the elapsed time with a small ✕, which
 * opens the end sheet (SAVE AND FINISH, DISCARD).
 */
@Composable
internal fun WorkoutTopBar(routineName: String, elapsedSeconds: Long, onBack: () -> Unit, onEnd: () -> Unit) {
    val colors = DinoTheme.colors
    Row(
        Modifier.fillMaxWidth().height(56.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SecondaryIconButton(R.drawable.ic_px_back, stringResource(R.string.cd_back_to_app), onBack)
        val titleStyle = DinoTheme.type.title.copy(fontSize = 24.sp, lineHeight = 28.sp)
        Text(
            routineName.uppercase(),
            style = titleStyle,
            color = colors.outline,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = shrinkToFit(titleStyle, min = 16.sp),
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        // Not raised, with the `danger` border like the old ✕, so it does not invite a casual tap.
        val endDescription = stringResource(R.string.cd_end_workout)
        Row(
            Modifier
                .height(48.dp)
                .clip(SteppedShape)
                .steppedBorder(colors.danger)
                .clickable(role = Role.Button, onClickLabel = endDescription, onClick = onEnd)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Up to 84dp, then the text shrinks: `1:05:23` or a large font never wraps.
            val clockStyle = DinoTheme.type.button
            Text(
                WorkoutFormat.clock(elapsedSeconds),
                style = clockStyle,
                color = colors.outline,
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                autoSize = shrinkToFit(clockStyle, min = 11.sp),
                modifier = Modifier.widthIn(max = 84.dp),
            )
            PixelIcon(R.drawable.ic_px_close, colors.danger, size = 16.dp)
        }
    }
}

@Composable
private fun ExerciseHeader(exercise: ActiveExerciseUi) {
    val colors = DinoTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ExerciseTile(exercise.icon)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(exercise.name, style = DinoTheme.type.heading, color = colors.outline, modifier = Modifier.semantics { heading() })
            Text(targetLine(exercise), style = DinoTheme.type.body.copy(fontSize = 14.sp, lineHeight = 19.sp), color = colors.muted)
        }
    }
}

/** "2 sets × 6 reps · last time 6 · 6". */
@Composable
private fun targetLine(exercise: ActiveExerciseUi): String {
    val sets = pluralStringResource(R.plurals.workout_sets, exercise.sets, exercise.sets)
    val reps = pluralStringResource(R.plurals.workout_reps, exercise.repMax, WorkoutFormat.reps(exercise.repMin, exercise.repMax))
    val target = stringResource(R.string.workout_target, sets, reps)
    if (exercise.kind == ExerciseKind.SHOW_ONLY || exercise.lastTime.isEmpty()) return target
    val locale = LocalConfiguration.current.locales[0]
    return "$target · " + stringResource(R.string.workout_last_time, WorkoutFormat.lastTime(exercise.lastTime, locale))
}

@Composable
private fun DoneSet(set: DoneSetUi, onOpenSet: (String) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val unit = pluralStringResource(R.plurals.workout_reps_unit, set.reps)
    SetRow(
        label = stringResource(R.string.workout_set_label, set.setIndex),
        value = set.reps.toString(),
        unit = if (set.weightKg != null) "$unit · ${WorkoutFormat.kg(set.weightKg, locale)} kg" else unit,
        onClick = { onOpenSet(set.id) },
        onClickLabel = stringResource(R.string.workout_edit_set),
        newBestTag = if (set.isNewBest) stringResource(R.string.label_new_best) else null,
    )
}

@Composable
private fun ActiveSet(exercise: ActiveExerciseUi, actions: WorkoutActions) {
    val colors = DinoTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val source = when {
        exercise.note.isNotBlank() -> stringResource(R.string.workout_note_preview, exercise.note)
        else -> when (exercise.preFillSource) {
            PreFill.Source.LAST_SESSION -> stringResource(R.string.workout_prefilled)
            PreFill.Source.EARLIER_SET -> stringResource(R.string.workout_prefilled_earlier_set)
            PreFill.Source.TARGET -> stringResource(R.string.workout_prefilled_target)
        }
    }
    // "… · tap the weight to type it, hold − or + to repeat" until a weight is typed once (decision 130).
    val footer = if (exercise.showsWeightHint) "$source · ${stringResource(R.string.weight_hint)}" else source
    // With a KG row both rows share the mock's geometry, so the − and + buttons line up.
    val valueWidth = if (exercise.weightKg != null) 104.dp else null
    val gap = if (exercise.weightKg != null) 12.dp else 16.dp
    ActiveSetCard(
        // A set past the target (ONE MORE SET) reads "SET 3", not "SET 3 OF 2".
        title = if (exercise.nextSetIndex > exercise.sets) {
            stringResource(R.string.workout_set_label, exercise.nextSetIndex)
        } else {
            stringResource(R.string.workout_set_of, exercise.nextSetIndex, exercise.sets)
        },
        footer = footer,
    ) {
        if (exercise.template != null) {
            Text(
                WorkoutFormat.template(exercise.template, exercise.reps),
                style = DinoTheme.type.body.copy(fontSize = 15.sp),
                color = colors.selText,
            )
        }
        Stepper(
            label = stringResource(R.string.label_reps),
            value = exercise.reps,
            onDecrease = { actions.onChangeReps(-1) },
            onIncrease = { actions.onChangeReps(1) },
            decreaseDescription = stringResource(R.string.cd_one_less_rep),
            increaseDescription = stringResource(R.string.cd_one_more_rep),
            modifier = Modifier.fillMaxWidth(),
            labelColor = mutedOnSelected(colors),
            valueWidth = valueWidth,
            gap = gap,
        )
        if (exercise.weightKg != null) {
            val kgText = WorkoutFormat.kg(exercise.weightKg, locale)
            Stepper(
                label = stringResource(R.string.label_kg),
                value = exercise.weightKg.toInt(),
                valueText = kgText,
                onDecrease = { actions.onChangeWeight(-exercise.weightStepKg) },
                onIncrease = { actions.onChangeWeight(exercise.weightStepKg) },
                decreaseDescription = stringResource(R.string.cd_less_kg),
                increaseDescription = stringResource(R.string.cd_more_kg),
                modifier = Modifier.fillMaxWidth(),
                labelColor = mutedOnSelected(colors),
                onValueClick = actions.onOpenWeight,
                valueClickDescription = stringResource(R.string.cd_type_weight, kgText),
                valueWidth = valueWidth,
                gap = gap,
            )
        }
    }
    PrimaryButton(
        stringResource(R.string.action_log_set),
        actions.onLogSet,
        Modifier.fillMaxWidth().height(64.dp),
        icon = R.drawable.ic_px_check,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val restDescription = stringResource(R.string.cd_rest_time, spokenDuration(exercise.restSeconds))
        SecondaryButton(
            WorkoutFormat.clock(exercise.restSeconds.toLong()),
            actions.onOpenRestPicker,
            Modifier.weight(1f).height(52.dp).semantics { contentDescription = restDescription },
            icon = R.drawable.ic_px_timer,
        )
        SecondaryButton(stringResource(R.string.action_note), actions.onOpenNote, Modifier.weight(1f).height(52.dp))
        SecondaryButton(stringResource(R.string.action_skip), actions.onSkip, Modifier.weight(1f).height(52.dp))
    }
}

/** A show-only exercise (jump rope): nothing to log, just DONE or SKIP. */
@Composable
private fun ShowOnlyPart(actions: WorkoutActions) {
    Text(
        stringResource(R.string.workout_show_only),
        style = DinoTheme.type.body,
        color = DinoTheme.colors.muted,
    )
    PrimaryButton(
        stringResource(R.string.action_done),
        actions.onLogSet,
        Modifier.fillMaxWidth().height(64.dp),
        icon = R.drawable.ic_px_check,
    )
}

/** The dotted box at the bottom: `NEXT Reverse curl   2 × 25`, or "Finish workout" after the last. */
@Composable
private fun NextBox(next: NextExerciseUi?) {
    val colors = DinoTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .dottedBorder(colors.muted)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            buildAnnotatedString {
                withStyle(DinoTheme.type.label.toSpanStyle().copy(color = colors.muted)) {
                    append(stringResource(R.string.label_next))
                }
                append(" ")
                append(next?.name ?: stringResource(R.string.workout_next_finish))
            },
            style = DinoTheme.type.body.copy(fontSize = 14.sp),
            color = colors.outline,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        if (next != null && next.kind != ExerciseKind.SHOW_ONLY) {
            Text(
                WorkoutFormat.setsTimesReps(next.sets, next.repMin, next.repMax),
                style = DinoTheme.type.button.copy(fontSize = 15.sp),
                color = colors.muted,
            )
        }
    }
}

/**
 * The running rest in a box where NEXT goes: the countdown, the exercise it leads to, −15s, +15s and SKIP.
 * Tapping the time opens the full rest screen.
 */
@Composable
private fun RestBox(rest: InlineRestUi, actions: WorkoutActions) {
    val colors = DinoTheme.colors
    val left = stringResource(R.string.cd_rest_left, spokenDuration(rest.remainingSeconds))
    val openFull = stringResource(R.string.cd_rest_open_full)
    Row(
        Modifier
            .fillMaxWidth()
            .dottedBorder(colors.muted)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = openFull, onClick = actions.onOpenRest)
                .clearAndSetSemantics { contentDescription = left },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val timeStyle = DinoTheme.type.numberXl.copy(fontSize = 40.sp, lineHeight = 40.sp)
            Text(
                WorkoutFormat.countdown(rest.remainingSeconds),
                style = timeStyle,
                color = colors.outline,
                maxLines = 1,
                softWrap = false,
                autoSize = shrinkToFit(timeStyle, min = 20.sp),
            )
            Text(
                rest.nextName,
                style = DinoTheme.type.body.copy(fontSize = 13.sp, lineHeight = 16.sp),
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        val less = stringResource(R.string.cd_rest_minus)
        val more = stringResource(R.string.cd_rest_plus)
        SmallRestButton(stringResource(R.string.rest_minus), less, actions.onRestMinus)
        SmallRestButton(stringResource(R.string.rest_plus), more, actions.onRestPlus)
        SmallRestButton(stringResource(R.string.action_skip), null, actions.onSkipRest, primary = true)
    }
}

@Composable
private fun SmallRestButton(text: String, description: String?, onClick: () -> Unit, primary: Boolean = false) {
    val colors = DinoTheme.colors
    RaisedBox(
        onClick = onClick,
        fill = if (primary) colors.primary else colors.surface,
        border = if (primary) colors.outline else colors.action,
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 48.dp)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
    ) {
        val style = DinoTheme.type.button.copy(fontSize = 14.sp)
        Text(
            text,
            style = style,
            color = if (primary) colors.onPrimary else colors.outline,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun Sheet(state: WorkoutUiState, actions: WorkoutActions) {
    when (val sheet = state.sheet) {
        WorkoutSheet.None -> Unit
        is WorkoutSheet.RestPicker -> RestPickerSheet(
            exerciseName = state.exercise?.name.orEmpty(),
            routineName = state.routineName,
            initialSeconds = sheet.seconds,
            onSave = actions.onSaveRest,
            onClose = actions.onCloseSheet,
        )
        is WorkoutSheet.Note -> NoteSheet(sheet.text, actions.onSaveNote, actions.onCloseSheet)
        is WorkoutSheet.EditSet -> EditSetSheet(
            sheet = sheet,
            onSave = { reps, kg -> actions.onSaveSet(sheet.setId, reps, kg) },
            onDelete = { actions.onDeleteSet(sheet.setId) },
            onClose = actions.onCloseSheet,
        )
        is WorkoutSheet.Weight -> WeightEntrySheet(sheet, actions.onSaveWeight, actions.onCloseSheet)
        WorkoutSheet.End -> EndWorkoutSheet(state.loggedSetCount, actions.onSaveAndFinish, actions.onDiscard, actions.onCloseSheet)
        WorkoutSheet.ExerciseList -> ExerciseListSheet(state.routineName, state.exercises, actions.onGoTo, actions.onCloseSheet)
    }
}

/** "2 minutes 30 seconds", for screen readers. */
@Composable
internal fun spokenDuration(totalSeconds: Int): String {
    val (minutes, seconds) = WorkoutFormat.minutesAndSeconds(totalSeconds)
    val minuteText = pluralStringResource(R.plurals.duration_minutes, minutes, minutes)
    val secondText = pluralStringResource(R.plurals.duration_seconds, seconds, seconds)
    return when {
        minutes == 0 -> secondText
        seconds == 0 -> minuteText
        else -> "$minuteText $secondText"
    }
}
