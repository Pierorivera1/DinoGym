package io.github.pierorivera1.dinogym.domain.rules

import kotlin.math.roundToLong

/**
 * The weight of a set (decision 130): typed in the weight sheet or moved with − / + by the
 * exercise's step. Body weight has its own range and precision ([BodyWeightRules]); both read
 * the typed text the same way ([parseDecimal]).
 */
object SetWeightRules {
    const val MIN_KG = 0.0
    const val MAX_KG = 500.0

    /** The step every exercise starts with: one 1.25 kg plate on each side. */
    const val DEFAULT_STEP_KG = 2.5

    /** The steps the sheet offers. 1.25 for micro plates, 2 for dumbbells that go 20, 22, 24. */
    val STEP_CHOICES_KG: List<Double> = listOf(1.0, 1.25, 2.0, 2.5, 5.0)

    /** Two decimals are kept, so 1.25 steps (`61.25`) survive and float noise does not. */
    fun round(kg: Double): Double = (kg * 100).roundToLong() / 100.0

    /** A typed weight, `62.5` or `62,5`. Null when it is not a number or is outside [MIN_KG]..[MAX_KG]. */
    fun parseKg(text: String): Double? = parseDecimal(text)?.let(::round)?.takeIf { it in MIN_KG..MAX_KG }

    /** One − ([steps] = -1) or + (1) of [stepKg], kept inside the accepted range. */
    fun nudge(kg: Double, steps: Int, stepKg: Double): Double = round(kg + steps * stepKg).coerceIn(MIN_KG, MAX_KG)

    /** A stored step, or the default when there is none or it is not one of [STEP_CHOICES_KG]. */
    fun stepOrDefault(stored: Double?): Double = stored?.takeIf { it in STEP_CHOICES_KG } ?: DEFAULT_STEP_KG
}

/**
 * A number typed with a decimal point or comma (`78.3`, `78,3`), surrounded by any spaces.
 * Null for anything else, NaN and infinity included. Shared by the body weight and set weight fields.
 */
fun parseDecimal(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
