package io.github.pierorivera1.dinogym.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pierorivera1.dinogym.R
import io.github.pierorivera1.dinogym.ui.theme.DinoTheme
import io.github.pierorivera1.dinogym.ui.theme.SteppedShape
import io.github.pierorivera1.dinogym.ui.theme.steppedBorder
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A number with big − and + buttons (64dp, easy to hit between sets), and a [label] on the
 * left (`REPS`, `KG`). The caller owns [value] and changes it in [onDecrease] / [onIncrease].
 * Holding − or + repeats the step ([StepButton], decision 130).
 * [decreaseDescription] and [increaseDescription] are what a screen reader says for the buttons.
 * [valueText] is what is shown for [value]; the weight stepper passes kilograms such as `22.5`.
 * [labelColor] is `muted` by default; inside the Day active set card (`select` fill) pass a
 * darker colour, since `muted` there is 3.77:1 (decision 127).
 *
 * With [onValueClick] the number sits in a `bg` box with an `outline` border that opens a way
 * to type it (the weight in the active set card, `WeightEntry.dc.html`); [valueClickDescription]
 * is what a screen reader says for it. [valueWidth] fixes the number's width, so two steppers
 * stacked in one card line up; [gap] is the space around the number.
 */
@Composable
fun Stepper(
    label: String,
    value: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseDescription: String,
    increaseDescription: String,
    modifier: Modifier = Modifier,
    valueText: String = value.toString(),
    labelColor: Color = DinoTheme.colors.muted,
    onValueClick: (() -> Unit)? = null,
    valueClickDescription: String? = null,
    valueWidth: Dp? = null,
    gap: Dp = 16.dp,
) {
    val colors = DinoTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = DinoTheme.type.label, color = labelColor)
        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            StepButton(onDecrease, decreaseDescription, R.drawable.ic_px_minus)
            val width = if (valueWidth != null) Modifier.width(valueWidth) else Modifier.widthIn(min = 72.dp)
            if (onValueClick != null) {
                TypeableValue(valueText, onValueClick, valueClickDescription, width)
            } else {
                Text(
                    text = valueText,
                    style = DinoTheme.type.numberXl,
                    color = colors.outline,
                    textAlign = TextAlign.Center,
                    modifier = width,
                )
            }
            StepButton(onIncrease, increaseDescription, R.drawable.ic_px_plus)
        }
    }
}

/** The number as a tappable box: `bg` fill, 2dp `outline` border, stepped, Pixelify 44sp. */
@Composable
private fun TypeableValue(text: String, onClick: () -> Unit, description: String?, width: Modifier) {
    val colors = DinoTheme.colors
    Box(
        width
            .height(64.dp)
            .clip(SteppedShape)
            .background(colors.bg)
            .steppedBorder(colors.outline)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        val style = DinoTheme.type.numberXl.copy(fontSize = 44.sp, lineHeight = 48.sp)
        Text(
            text = text,
            style = style,
            color = colors.outline,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            // `102.25` at 44sp is wider than the box; it shrinks instead of wrapping.
            autoSize = shrinkToFit(style, min = 20.sp),
        )
    }
}

/**
 * A 64dp − or + button that repeats while held (decision 130): a tap steps once; held, it steps
 * after [HoldRepeat.FIRST_DELAY_MS] and then every [HoldRepeat.REPEAT_MS] until released. The
 * button keeps its click semantics, so TalkBack and keyboards step once per activation.
 */
@Composable
internal fun StepButton(
    onStep: () -> Unit,
    description: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier.size(64.dp),
    iconSize: Dp = 32.dp,
) {
    val colors = DinoTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val step by rememberUpdatedState(onStep)
    // Set once a hold has stepped, so the click that ends the press does not step again.
    val held = remember { HeldFlag() }
    LaunchedEffect(interaction) {
        var repeating: Job? = null
        interaction.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> {
                    held.value = false
                    repeating?.cancel()
                    repeating = launch {
                        HoldRepeat.repeatWhileHeld {
                            held.value = true
                            step()
                        }
                    }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> repeating?.cancel()
            }
        }
    }
    RaisedBox(
        onClick = { if (held.value) held.value = false else step() },
        fill = colors.surface,
        border = colors.outline,
        modifier = modifier.semantics { contentDescription = description },
        interactionSource = interaction,
    ) {
        PixelIcon(icon, colors.outline, size = iconSize)
    }
}

/** A plain holder: reading it must not recompose anything. */
private class HeldFlag(var value: Boolean = false)

/** The timing of a held − or + (decision 130). */
object HoldRepeat {
    /** How long a press must last before it starts repeating; shorter is a tap. */
    const val FIRST_DELAY_MS = 400L

    /** One step every 100 ms while held: 60 kg from 0 in 2.5 kg steps takes about 2.7 s. */
    const val REPEAT_MS = 100L

    /** Calls [step] after [FIRST_DELAY_MS], then every [REPEAT_MS], until the caller cancels it. */
    suspend fun repeatWhileHeld(step: () -> Unit) {
        delay(FIRST_DELAY_MS)
        while (true) {
            step()
            delay(REPEAT_MS)
        }
    }
}
