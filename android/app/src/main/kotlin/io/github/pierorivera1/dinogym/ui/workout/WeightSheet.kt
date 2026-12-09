package io.github.pierorivera1.dinogym.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pierorivera1.dinogym.R
import io.github.pierorivera1.dinogym.domain.rules.SetWeightRules
import io.github.pierorivera1.dinogym.ui.bodyweight.KgField
import io.github.pierorivera1.dinogym.ui.components.PrimaryButton
import io.github.pierorivera1.dinogym.ui.components.SegmentedControl
import io.github.pierorivera1.dinogym.ui.components.StepButton
import io.github.pierorivera1.dinogym.ui.components.WindowSheet
import io.github.pierorivera1.dinogym.ui.theme.DinoTheme

/**
 * WEIGHT · SET n (`WeightEntry.dc.html`, decision 130): the weight typed with the decimal
 * keyboard (comma or point, 0–500 kg), − / + by the step, the exercise's step chosen from
 * 1 · 1.25 · 2 · 2.5 · 5, and DONE. DONE hands [onDone] the weight and the step; nothing is
 * logged. Close and Back discard what was typed and the step choice. An invalid weight keeps
 * the sheet open with a `danger` border and line, as the body weight sheet does.
 */
@Composable
fun WeightEntrySheet(sheet: WorkoutSheet.Weight, onDone: (weightKg: Double, stepKg: Double) -> Unit, onClose: () -> Unit) {
    val colors = DinoTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    var text by rememberSaveable { mutableStateOf(WorkoutFormat.kg(sheet.weightKg, locale)) }
    var stepKg by rememberSaveable { mutableDoubleStateOf(SetWeightRules.stepOrDefault(sheet.stepKg)) }
    var showError by rememberSaveable { mutableStateOf(false) }

    fun nudge(steps: Int) {
        val base = SetWeightRules.parseKg(text) ?: sheet.weightKg
        text = WorkoutFormat.kg(SetWeightRules.nudge(base, steps, stepKg), locale)
        showError = false
    }

    fun done() {
        val kg = SetWeightRules.parseKg(text)
        if (kg == null) showError = true else onDone(kg, stepKg)
    }

    WindowSheet(stringResource(R.string.weight_sheet_title, sheet.setIndex), onClose, stringResource(R.string.cd_close)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.label_kg), style = DinoTheme.type.label, color = colors.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                StepButton({ nudge(-1) }, stringResource(R.string.cd_less_kg), R.drawable.ic_px_minus)
                KgField(
                    text = text,
                    error = if (showError) stringResource(R.string.weight_sheet_error) else null,
                    onChange = {
                        text = it
                        showError = false
                    },
                    onDone = ::done,
                    width = 140.dp,
                    maxLength = 6,
                    autoFocus = true,
                )
                StepButton({ nudge(1) }, stringResource(R.string.cd_more_kg), R.drawable.ic_px_plus)
            }
        }
        if (showError) {
            Text(
                stringResource(R.string.weight_sheet_error),
                style = DinoTheme.type.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = colors.danger,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.weight_step_label),
                style = DinoTheme.type.label.copy(fontSize = 13.sp, lineHeight = 16.sp),
                color = colors.muted,
            )
            val choices = SetWeightRules.STEP_CHOICES_KG
            SegmentedControl(
                options = choices.map { WorkoutFormat.kg(it, locale) },
                selectedIndex = choices.indexOf(stepKg),
                onSelect = { stepKg = choices[it] },
            )
            Text(
                stringResource(R.string.weight_step_help, sheet.exerciseName),
                style = DinoTheme.type.body.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = colors.muted,
            )
        }
        PrimaryButton(stringResource(R.string.weight_sheet_done), ::done, Modifier.fillMaxWidth().height(60.dp))
    }
}
