package io.github.pierorivera1.dinogym.data.repository

import io.github.pierorivera1.dinogym.data.local.LocalFlagDao
import io.github.pierorivera1.dinogym.data.local.LocalFlagEntity
import io.github.pierorivera1.dinogym.data.local.PreferenceDao
import io.github.pierorivera1.dinogym.data.local.PreferenceEntity
import io.github.pierorivera1.dinogym.domain.rules.SetWeightRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The − / + step of each exercise's weight, and whether the weight hint still shows (decision 130).
 *
 * The step follows the account: it is a synced `preference` row keyed `weight_step_kg/<exerciseId>`
 * holding a plain decimal (`1.25`). An exercise without a row uses [SetWeightRules.DEFAULT_STEP_KG].
 * The hint ("tap the weight to type it…") belongs to this phone, so it is a `local_flag`.
 */
@Singleton
class WeightStepRepository @Inject constructor(
    private val preferenceDao: PreferenceDao,
    private val localFlagDao: LocalFlagDao,
    private val clock: Clock,
) {

    /** The steps that were set, by exercise id. Missing ids use the default. */
    fun observeSteps(): Flow<Map<String, Double>> = preferenceDao.observeMatching("$KEY_PREFIX*").map { rows ->
        rows.mapNotNull { row ->
            val step = row.value.toDoubleOrNull()?.takeIf { it in SetWeightRules.STEP_CHOICES_KG } ?: return@mapNotNull null
            row.key.removePrefix(KEY_PREFIX) to step
        }.toMap()
    }

    /** Stores [stepKg] for [exerciseId]; a value that is not one of the choices is ignored. */
    suspend fun setStep(exerciseId: String, stepKg: Double) {
        if (stepKg !in SetWeightRules.STEP_CHOICES_KG) return
        preferenceDao.put(PreferenceEntity(key(exerciseId), stepKg.toString(), updatedAt = clock.millis()))
    }

    /** True until a weight has been typed once with DONE on this phone. */
    fun observeHintShown(): Flow<Boolean> = localFlagDao.observe(HINT_DONE_FLAG).map { it == null }

    /** A weight was typed: the hint has done its job. */
    suspend fun markWeightTyped() {
        localFlagDao.put(LocalFlagEntity(HINT_DONE_FLAG, clock.millis().toString()))
    }

    companion object {
        const val KEY_PREFIX = "weight_step_kg/"
        const val HINT_DONE_FLAG = "weight_typed_once"

        fun key(exerciseId: String) = "$KEY_PREFIX$exerciseId"

        /** [steps] for [exerciseId], or the default. */
        fun stepFor(steps: Map<String, Double>, exerciseId: String): Double = SetWeightRules.stepOrDefault(steps[exerciseId])
    }
}
