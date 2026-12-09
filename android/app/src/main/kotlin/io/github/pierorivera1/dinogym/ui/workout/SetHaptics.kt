package io.github.pierorivera1.dinogym.ui.workout

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/** Gap between the two pulses of the NEW BEST haptic, long enough to feel as two. */
private const val NEW_BEST_GAP_MILLIS = 120L

/**
 * The LOG SET haptic (decision 125): one confirm tick, or for a NEW BEST a confirm followed by
 * a heavier long-press pulse. `performHapticFeedback` follows the system's touch-feedback
 * setting, so a user who turned haptics off feels nothing, and needs no VIBRATE permission.
 *
 * The second pulse is posted on the View, not run in a coroutine, so it still plays when the
 * screen navigates to the rest timer straight after.
 */
internal fun View.setLoggedHaptic(newBest: Boolean) {
    val confirm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.VIRTUAL_KEY
    }
    performHapticFeedback(confirm)
    if (newBest) postDelayed({ performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }, NEW_BEST_GAP_MILLIS)
}
