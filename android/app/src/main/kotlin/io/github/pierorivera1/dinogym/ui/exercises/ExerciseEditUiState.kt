package io.github.pierorivera1.dinogym.ui.exercises

import io.github.pierorivera1.dinogym.domain.model.Exercise
import io.github.pierorivera1.dinogym.domain.model.ExerciseIcon
import io.github.pierorivera1.dinogym.domain.model.ExerciseKind
import io.github.pierorivera1.dinogym.domain.rules.PatternRules

/** Everything the exercise editor shows. Built by [ExerciseEditRules.uiState]. */
data class ExerciseEditUiState(
    val isLoading: Boolean = true,
    /** The exercise does not exist (or was deleted): the screen says so. */
    val isMissing: Boolean = false,
    val name: String = "",
    val icon: ExerciseIcon = ExerciseIcon.GENERIC,
    val kind: ExerciseKind = ExerciseKind.REPS,
    /** The pattern as typed, for PATTERN. Kept while another kind is chosen, so it is not lost. */
    val pattern: String = "",
    val weightEnabled: Boolean = false,
    val archived: Boolean = false,
    /** Names of the routines that use it, for the note under ARCHIVE. */
    val usedIn: List<String> = emptyList(),
    /**
     * While the sheet asks before switching to SHOW ONLY: the sets logged for the exercise
     * (more than 0). Null when no sheet is open.
     */
    val showOnlyConfirm: Int? = null,
) {
    /** A blank name is shown as an error and not saved. */
    val nameError: Boolean get() = name.isBlank()

    /** A pattern without `{n}` is shown as an error and not saved. */
    val patternError: Boolean get() = kind == ExerciseKind.TEMPLATE && !PatternRules.isValid(pattern)
}

/**
 * The editor's rules as plain functions, so they are unit-tested: what the screen shows for
 * the exercise being edited, and what of it may be written to the database.
 */
object ExerciseEditRules {

    /** The number used in the pattern preview: `3s + 4 pulls + 3s`. */
    const val PREVIEW_NUMBER = 4

    fun uiState(draft: Exercise, usedIn: List<String>, showOnlyConfirm: Int? = null) = ExerciseEditUiState(
        isLoading = false,
        showOnlyConfirm = showOnlyConfirm,
        name = draft.name,
        icon = draft.icon,
        kind = draft.kind,
        pattern = draft.template.orEmpty(),
        weightEnabled = draft.weightEnabled,
        archived = draft.archived,
        usedIn = usedIn,
    )

    /**
     * What to write for [draft], given what is [saved] now. Invalid fields are not written:
     * a blank name keeps the saved name, and a pattern without `{n}` keeps the saved pattern.
     * Edits are stored as they happen (decision 41), so this runs on every change.
     */
    fun toStore(draft: Exercise, saved: Exercise): Exercise = draft.copy(
        name = draft.name.trim().ifEmpty { saved.name },
        template = if (PatternRules.isValid(draft.template)) draft.template else saved.template,
    )

    /**
     * Whether switching from [from] to [to] needs a confirmation first: only to SHOW ONLY, and
     * only with sets already logged. A show-only exercise is never logged and leaves PROGRESS
     * (decision 47), so its history would drop out of sight. REPS and PATTERN both log reps,
     * so switching between them hides nothing.
     */
    fun needsKindConfirm(from: ExerciseKind, to: ExerciseKind, loggedSets: Int): Boolean =
        to == ExerciseKind.SHOW_ONLY && from != ExerciseKind.SHOW_ONLY && loggedSets > 0

    /**
     * Whether an exercise `+ NEW` just created is left as it was made, so leaving the editor
     * deletes it instead of keeping a "New exercise" for good (decision 129). [stored] is what
     * the draft writes ([toStore]): a blank name keeps the default. The database checks again
     * that no routine and no logged set uses it.
     */
    fun isUntouchedNew(stored: Exercise, defaultName: String): Boolean =
        stored.name == defaultName && stored.icon == ExerciseIcon.GENERIC && stored.kind == ExerciseKind.REPS &&
            !stored.weightEnabled && !stored.archived

    /**
     * Switching how the exercise is logged. Choosing PATTERN with no usable pattern yet starts
     * one with just `{n}`, so the stored pattern is never missing for a pattern exercise.
     */
    fun withKind(draft: Exercise, kind: ExerciseKind): Exercise =
        if (kind == ExerciseKind.TEMPLATE && !PatternRules.isValid(draft.template)) {
            draft.copy(kind = kind, template = PatternRules.DEFAULT)
        } else {
            draft.copy(kind = kind)
        }
}
