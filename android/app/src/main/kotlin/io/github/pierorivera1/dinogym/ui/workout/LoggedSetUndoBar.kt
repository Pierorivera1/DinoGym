package io.github.pierorivera1.dinogym.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.pierorivera1.dinogym.R
import io.github.pierorivera1.dinogym.ui.components.UndoBar

/**
 * UNDO after LOG SET (decision 131): "Set 1 of Pull-ups logged · 7 reps", plus " · 60 kg"
 * for a weighted set. The [UndoBar] closes itself after 5 s (longer with accessibility
 * timeouts) and calls [onTimeout].
 */
@Composable
internal fun LoggedSetUndoBar(set: LoggedSet, onUndo: () -> Unit, onTimeout: () -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val reps = pluralStringResource(R.plurals.workout_reps, set.reps, set.reps.toString())
    val values = if (set.weightKg != null) "$reps · ${WorkoutFormat.kg(set.weightKg, locale)} kg" else reps
    val message = stringResource(R.string.workout_undo_logged, set.setIndex, set.exerciseName, values)
    // Keyed by the set, so a new set with the same text restarts the 5 s.
    key(set.setId) { UndoBar(message = message, onUndo = onUndo, onTimeout = onTimeout, modifier = modifier) }
}
