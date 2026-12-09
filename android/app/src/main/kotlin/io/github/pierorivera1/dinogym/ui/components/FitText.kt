package io.github.pierorivera1.dinogym.ui.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Auto-size for one-line text that must not wrap or be cut (button labels, clocks, segment
 * labels): it keeps [style]'s size when the text fits, which is every default-size layout of the
 * mocks, and shrinks in 0.5sp steps down to [min] only when a large system font, a long name or
 * a Spanish label would not fit (decision 127). Pair it with `maxLines = 1`, `softWrap = false`
 * and `TextOverflow.Ellipsis`, so the last resort is an ellipsis, never half a word.
 * The same approach as the bottom bar labels.
 */
internal fun shrinkToFit(style: TextStyle, min: TextUnit): TextAutoSize =
    TextAutoSize.StepBased(minFontSize = min, maxFontSize = style.fontSize, stepSize = 0.5.sp)
