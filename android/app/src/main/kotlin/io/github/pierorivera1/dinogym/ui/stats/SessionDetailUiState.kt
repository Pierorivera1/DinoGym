package io.github.pierorivera1.dinogym.ui.stats

import io.github.pierorivera1.dinogym.data.repository.SessionDetail
import io.github.pierorivera1.dinogym.domain.model.ExerciseIcon
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.domain.model.ProgramType
import io.github.pierorivera1.dinogym.domain.rules.WeightField
import io.github.pierorivera1.dinogym.data.repository.WeightStepRepository
import io.github.pierorivera1.dinogym.domain.rules.SetWeightRules
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Everything the past-session screen shows. */
data class SessionDetailUiState(
    val isLoading: Boolean = true,
    /** The session was deleted (or never existed). */
    val isMissing: Boolean = false,
    val routineName: String = "",
    val date: LocalDate? = null,
    val durationSeconds: Long = 0,
    val setCount: Int = 0,
    /** One card per exercise, in routine order. */
    val exercises: List<SessionExercise> = emptyList(),
    /** The set whose stepper is open under its card, or null. */
    val editing: EditingSet? = null,
    /** The delete dialog is open. */
    val confirmingDelete: Boolean = false,
)

/** One exercise card: icon, name, an optional note line, and a chip per set. */
data class SessionExercise(
    val exerciseId: String,
    val name: String,
    val icon: ExerciseIcon,
    /** The pattern (`3s + {n} pulls + 3s`) of a pattern exercise, shown under the name. */
    val template: String?,
    /** Set 1 set a new best in this session: the chip gets a ▲ and the card says so. */
    val isNewBest: Boolean,
    val sets: List<SetChip>,
    /** The exercise shows the weight field ([WeightField]): its sets can get a weight in the editor. */
    val showsWeight: Boolean = false,
    /** The exercise's − / + step for the weight (decision 130). */
    val weightStepKg: Double = SetWeightRules.DEFAULT_STEP_KG,
)

/** One set chip: `SET n` over the reps. */
data class SetChip(val setId: String, val setIndex: Int, val reps: Int, val weightKg: Double?)

/**
 * The set being changed. [reps] and [weightKg] are what the stepper shows, ahead of the
 * database. [weightKg] is null while the set has no weight. The KG stepper shows when the set
 * has a weight or the exercise shows the weight field ([showsWeight]), starting at 0 for a
 * set logged without one; [loggedWeightKg] is the weight when the editor opened, so going
 * back to 0 keeps such a set without weight (decision 128).
 */
data class EditingSet(
    val setId: String,
    val exerciseId: String,
    val setIndex: Int,
    /** How many sets the exercise has in this session, for `SET 2 OF 2`. */
    val setCount: Int,
    val reps: Int,
    val weightKg: Double?,
    val showsWeight: Boolean = weightKg != null,
    val loggedWeightKg: Double? = weightKg,
    /** The exercise's − / + step for the weight (decision 130). */
    val weightStepKg: Double = SetWeightRules.DEFAULT_STEP_KG,
) {
    val hasWeightStepper: Boolean get() = showsWeight || weightKg != null

    /** − / + on the KG stepper, [steps] of the exercise's [weightStepKg]; within 0–500 kg. */
    fun stepWeight(steps: Int): EditingSet {
        if (!hasWeightStepper) return this
        val kg = SetWeightRules.nudge(weightKg ?: 0.0, steps, weightStepKg)
        return copy(weightKg = WeightField.edited(loggedWeightKg, kg))
    }
}

/** Builds [SessionDetailUiState]. A plain function, so it is unit-tested. */
object SessionDetailMapper {
    /**
     * [newBests] are the exercise ids whose set 1 set a new best in this session; [weightSteps]
     * the exercises' weight steps that were set (decision 130).
     */
    fun map(
        detail: SessionDetail?,
        newBests: Set<String>,
        zone: ZoneId,
        weightSteps: Map<String, Double> = emptyMap(),
    ): SessionDetailUiState {
        if (detail == null) return SessionDetailUiState(isLoading = false, isMissing = true)
        val session = detail.session
        val programType = detail.programType ?: ProgramType.CALISTHENICS
        return SessionDetailUiState(
            isLoading = false,
            routineName = detail.routineName,
            date = Instant.ofEpochMilli(session.startedAt).atZone(zone).toLocalDate(),
            durationSeconds = ((session.endedAt ?: session.startedAt) - session.startedAt).coerceAtLeast(0) / 1000,
            setCount = detail.exercises.sumOf { it.sets.size },
            exercises = detail.exercises.map { (exercise, sets) ->
                SessionExercise(
                    exerciseId = exercise.id,
                    name = exercise.name,
                    icon = exercise.icon,
                    template = exercise.template.takeIf { exercise.kind == ExerciseKind.TEMPLATE && !it.isNullOrBlank() },
                    isNewBest = exercise.id in newBests,
                    sets = sets.map { SetChip(it.id, it.setIndex, it.reps, it.weightKg) },
                    showsWeight = WeightField.isShown(programType, exercise.weightEnabled),
                    weightStepKg = WeightStepRepository.stepFor(weightSteps, exercise.id),
                )
            },
        )
    }
}
