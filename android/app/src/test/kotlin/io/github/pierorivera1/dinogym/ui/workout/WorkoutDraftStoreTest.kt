package io.github.pierorivera1.dinogym.ui.workout

import android.app.Application
import android.os.Bundle
import android.os.Parcel
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * What is typed for the set not logged yet survives process death (decision 128): the saved
 * state goes through a [Parcel], as Android does when it kills the app in the background,
 * and a new [SavedStateHandle] built from it gives the same draft and note back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class WorkoutDraftStoreTest {

    /** Saves [handle] the way the framework does, parcels it, and restores a new handle. */
    private fun afterProcessDeath(handle: SavedStateHandle): SavedStateHandle {
        val saved: Bundle = handle.savedStateProvider().saveState()
        val parcel = Parcel.obtain()
        try {
            saved.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            val restored = parcel.readBundle(javaClass.classLoader)
            return SavedStateHandle.createHandle(restored, null)
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun draftAndNoteSurviveProcessDeath() = runTest {
        val handle = SavedStateHandle()
        WorkoutDraftStore(handle).apply {
            draft = SetDraft(exerciseId = "bench", setIndex = 2, reps = 7, weightKg = 62.5)
            note = "left shoulder"
        }

        val after = WorkoutDraftStore(afterProcessDeath(handle))
        assertEquals(SetDraft("bench", 2, 7, 62.5), after.draft)
        assertEquals(SetDraft("bench", 2, 7, 62.5), after.draftFlow.first())
        assertEquals("left shoulder", after.note)
        assertEquals("left shoulder", after.noteFlow.value)
    }

    @Test
    fun aDraftWithoutWeightStaysWithoutWeight() = runTest {
        val handle = SavedStateHandle()
        WorkoutDraftStore(handle).draft = SetDraft("pull-up", 1, 6, null)

        val after = WorkoutDraftStore(afterProcessDeath(handle))
        assertEquals(SetDraft("pull-up", 1, 6, null), after.draft)
    }

    @Test
    fun clearEmptiesBoth() = runTest {
        val handle = SavedStateHandle()
        WorkoutDraftStore(handle).apply {
            draft = SetDraft("bench", 1, 8, 60.0)
            note = "easy"
            clear()
        }
        val after = WorkoutDraftStore(afterProcessDeath(handle))
        assertNull(after.draft)
        assertNull(after.draftFlow.first())
        assertEquals("", after.note)
    }

    @Test
    fun nothingSavedStartsEmpty() = runTest {
        val store = WorkoutDraftStore(SavedStateHandle())
        assertNull(store.draftFlow.first())
        assertEquals("", store.noteFlow.value)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun oneAtATimeDropsATapWhileAWriteRuns() = runTest(UnconfinedTestDispatcher()) {
        val guard = OneAtATime()
        val gate = CompletableDeferred<Unit>()
        var runs = 0

        assertTrue(guard.launch(this) { runs++; gate.await() })
        // A double tap while the first write is still running is dropped.
        assertFalse(guard.launch(this) { runs++ })
        assertEquals(1, runs)

        gate.complete(Unit)
        assertTrue(guard.launch(this) { runs++ })
        assertEquals(2, runs)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun oneAtATimeIsFreeAgainAfterAFailure() = runTest(UnconfinedTestDispatcher()) {
        val guard = OneAtATime()
        // A scope that swallows the failure, like a crash handler would; the guard must still reset.
        val failing = CoroutineScope(coroutineContext.minusKey(Job) + SupervisorJob() + CoroutineExceptionHandler { _, _ -> })
        assertTrue(guard.launch(failing) { error("disk full") })
        assertTrue(guard.launch(this) { })
    }
}
