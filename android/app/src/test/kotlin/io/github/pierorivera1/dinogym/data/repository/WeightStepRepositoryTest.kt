package io.github.pierorivera1.dinogym.data.repository

import io.github.pierorivera1.dinogym.data.local.PreferenceDao
import io.github.pierorivera1.dinogym.data.local.PreferenceEntity
import io.github.pierorivera1.dinogym.reminders.FakeLocalFlagDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** `preference` in memory; only the trailing-`*` GLOB the repository uses. */
private class FakePreferenceDao : PreferenceDao {
    val rows = MutableStateFlow(mapOf<String, PreferenceEntity>())
    override fun observe(key: String): Flow<String?> = rows.map { it[key]?.takeIf { r -> r.deletedAt == null }?.value }
    override fun observeMatching(pattern: String): Flow<List<PreferenceEntity>> = rows.map { all ->
        all.values.filter { it.deletedAt == null && it.key.startsWith(pattern.removeSuffix("*")) }
    }
    override suspend fun put(preference: PreferenceEntity) {
        rows.value += preference.key to preference
    }
    override suspend fun clear(key: String, now: Long) {
        rows.value[key]?.let { rows.value += key to it.copy(deletedAt = now, updatedAt = now) }
    }
}

/** The per-exercise weight step and the hint flag (decision 130). */
class WeightStepRepositoryTest {

    private val prefs = FakePreferenceDao()
    private val flags = FakeLocalFlagDao()
    private val repo = WeightStepRepository(prefs, flags, Clock.fixed(Instant.ofEpochMilli(5_000), ZoneOffset.UTC))

    @Test
    fun aStepIsASyncedPreferencePerExercise() = runTest {
        repo.setStep("bench", 1.25)
        val row = prefs.rows.value.getValue("weight_step_kg/bench")
        assertEquals("1.25", row.value)
        assertEquals(5_000L, row.updatedAt)
        assertEquals(mapOf("bench" to 1.25), repo.observeSteps().first())
    }

    @Test
    fun otherPreferencesAndBadValuesAreIgnored() = runTest {
        prefs.put(PreferenceEntity("body_weight_goal_kg", "76.0", 1))
        prefs.put(PreferenceEntity("weight_step_kg/rows", "3", 1))
        prefs.put(PreferenceEntity("weight_step_kg/curl", "two", 1))
        prefs.put(PreferenceEntity("weight_step_kg/press", "2.0", 1))
        assertEquals(mapOf("press" to 2.0), repo.observeSteps().first())
    }

    @Test
    fun aStepThatIsNotAChoiceIsNotStored() = runTest {
        repo.setStep("bench", 3.0)
        assertTrue(prefs.rows.value.isEmpty())
    }

    @Test
    fun anExerciseWithoutAStepUsesTheDefault() {
        assertEquals(2.5, WeightStepRepository.stepFor(emptyMap(), "bench"), 0.0)
        assertEquals(5.0, WeightStepRepository.stepFor(mapOf("bench" to 5.0), "bench"), 0.0)
    }

    @Test
    fun theHintShowsUntilAWeightIsTyped() = runTest {
        assertTrue(repo.observeHintShown().first())
        repo.markWeightTyped()
        assertFalse(repo.observeHintShown().first())
    }
}
