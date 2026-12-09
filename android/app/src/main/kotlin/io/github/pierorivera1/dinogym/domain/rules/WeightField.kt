package io.github.pierorivera1.dinogym.domain.rules

import io.github.pierorivera1.dinogym.domain.model.ProgramType

/**
 * Whether the weight input shows for an exercise (decision 26): always in a Gym
 * program; in a Calisthenics program only when the exercise has its weight switch on
 * (for example weighted dips).
 */
object WeightField {
    fun isShown(programType: ProgramType, exerciseWeightEnabled: Boolean): Boolean =
        programType == ProgramType.GYM || exerciseWeightEnabled

    /**
     * The weight to save after correcting a logged set with the KG stepper (decision 128).
     * A set logged without weight ([logged] null) stays without weight while the stepper is
     * at 0, so a bodyweight set never becomes "0 kg"; any other value is saved as it is.
     */
    fun edited(logged: Double?, stepper: Double): Double? =
        if (logged == null && stepper == 0.0) null else stepper
}
