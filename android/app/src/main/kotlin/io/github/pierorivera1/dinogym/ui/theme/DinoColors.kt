package io.github.pierorivera1.dinogym.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Every colour token from docs/DESIGN.md "Tokens". Screens read these through
 * [DinoTheme.colors] instead of M3's ColorScheme, because the design has more
 * roles (select, action, bands, the selected-state trio) than M3 offers.
 */
@Immutable
data class DinoColors(
    val isNight: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val outline: Color,
    val muted: Color,
    val faint: Color,
    val primary: Color,
    val onPrimary: Color,
    val select: Color,
    val onSelect: Color,
    val action: Color,
    val danger: Color,
    val success: Color,
    val shadow: Color,
    val bandHigh: Color,
    val bandLow: Color,
    val scrim: Color,
    val bestRow: Color,
    // Selected state: a yellow outline in Night, a butter-yellow fill in Day.
    val selBg: Color,
    val selBorder: Color,
    val selText: Color,
    // Day-only decorative fills. Night has no equivalent, so they are null there.
    val pink: Color?,
    val teal: Color?,
)

/**
 * The dark theme, softened in decision 133: a lifted background instead of near-black, text
 * and borders at about 87% white instead of pure white (less glare and halation), and
 * desaturated accents, following Material's dark theme guidance. The hard shadow is darker
 * than the background, so floating things sit on it instead of glowing violet.
 */
val NightColors = DinoColors(
    isNight = true,
    bg = Color(0xFF17141F),
    surface = Color(0xFF221E2C),
    surface2 = Color(0xFF2F2A3B),
    outline = Color(0xFFDDD8E4),
    muted = Color(0xFFA59EB3),
    faint = Color(0xFF6F6880),
    primary = Color(0xFFB4A0F0),
    onPrimary = Color(0xFF17141F),
    select = Color(0xFFE6CC6E),
    onSelect = Color(0xFF17141F),
    action = Color(0xFFDDAE6E),
    danger = Color(0xFFEC8585),
    success = Color(0xFF86CC97),
    shadow = Color(0xFF09070D),
    bandHigh = Color.White.copy(alpha = 0.12f),
    bandLow = Color.Black.copy(alpha = 0.30f),
    scrim = Color(0xFF09070D).copy(alpha = 0.72f),
    bestRow = Color(0xFF86CC97).copy(alpha = 0.12f),
    selBg = Color(0xFF221E2C),
    selBorder = Color(0xFFE6CC6E),
    selText = Color(0xFFE6CC6E),
    pink = null,
    teal = null,
)

/** The light theme. */
val DayColors = DinoColors(
    isNight = false,
    bg = Color(0xFFFBF3E8),
    surface = Color(0xFFFFFDF8),
    surface2 = Color(0xFFF3E6D6),
    outline = Color(0xFF33213F),
    muted = Color(0xFF7A6684),
    faint = Color(0xFF7A6684),
    primary = Color(0xFF6B4FC8),
    onPrimary = Color(0xFFFBF3E8),
    select = Color(0xFFFBDA61),
    onSelect = Color(0xFF33213F),
    action = Color(0xFF33213F),
    danger = Color(0xFFB8326A),
    success = Color(0xFF2F7D45),
    shadow = Color(0xFF33213F),
    bandHigh = Color.White.copy(alpha = 0.60f),
    bandLow = Color(0xFF33213F).copy(alpha = 0.25f),
    scrim = Color(0xFF33213F).copy(alpha = 0.55f),
    bestRow = Color(0xFFE3F3E6),
    selBg = Color(0xFFFBDA61),
    selBorder = Color(0xFF33213F),
    selText = Color(0xFF33213F),
    pink = Color(0xFFF2B6C6),
    teal = Color(0xFF9FDCD4),
)
