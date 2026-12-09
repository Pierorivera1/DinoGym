package io.github.pierorivera1.dinogym.ui.workout

import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * What the user typed for the set not logged yet: the stepper values ([SetDraft]) and the
 * note. They live in the [SavedStateHandle], so they come back when Android kills the app in
 * the background mid-set and the user returns (decision 128). Logged sets are in Room already.
 *
 * The draft is stored as a [Bundle] of plain values, so no Parcelable is needed.
 */
internal class WorkoutDraftStore(private val handle: SavedStateHandle) {

    val draftFlow: Flow<SetDraft?> = handle.getStateFlow<Bundle?>(KEY_DRAFT, null).map { it?.toSetDraft() }
    val noteFlow: StateFlow<String> = handle.getStateFlow(KEY_NOTE, "")

    var draft: SetDraft?
        get() = handle.get<Bundle>(KEY_DRAFT)?.toSetDraft()
        set(value) {
            handle[KEY_DRAFT] = value?.toBundle()
        }

    var note: String
        get() = noteFlow.value
        set(value) {
            handle[KEY_NOTE] = value
        }

    /** After a set is logged or the exercise is left: nothing typed is pending any more. */
    fun clear() {
        draft = null
        note = ""
    }

    private fun SetDraft.toBundle() = Bundle().apply {
        putString(EXERCISE_ID, exerciseId)
        putInt(SET_INDEX, setIndex)
        putInt(REPS, reps)
        weightKg?.let { putDouble(WEIGHT_KG, it) }
    }

    private fun Bundle.toSetDraft(): SetDraft? = SetDraft(
        exerciseId = getString(EXERCISE_ID) ?: return null,
        setIndex = getInt(SET_INDEX),
        reps = getInt(REPS),
        weightKg = if (containsKey(WEIGHT_KG)) getDouble(WEIGHT_KG) else null,
    )

    private companion object {
        const val KEY_DRAFT = "workout.draft"
        const val KEY_NOTE = "workout.note"
        const val EXERCISE_ID = "exerciseId"
        const val SET_INDEX = "setIndex"
        const val REPS = "reps"
        const val WEIGHT_KG = "weightKg"
    }
}

/**
 * Runs one write at a time: a tap while one is running is dropped, so a double tap cannot log
 * two sets, finish twice or discard twice (and send its navigation event twice).
 */
internal class OneAtATime {
    private var busy = false

    /** Starts [block] in [scope] unless one is running; returns whether it started. */
    fun launch(scope: CoroutineScope, block: suspend () -> Unit): Boolean {
        if (busy) return false
        busy = true
        scope.launch {
            try {
                block()
            } finally {
                busy = false
            }
        }
        return true
    }
}
