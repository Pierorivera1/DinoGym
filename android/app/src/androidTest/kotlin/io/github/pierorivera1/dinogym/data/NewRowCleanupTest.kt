package io.github.pierorivera1.dinogym.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.pierorivera1.dinogym.domain.model.ExerciseIcon
import io.github.pierorivera1.dinogym.domain.model.ProgramType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Decision 129: a row `+ NEW` created and nobody touched is soft-deleted when its editor
 * closes; anything in use stays. Also the logged-set count behind the SHOW ONLY question.
 */
@RunWith(AndroidJUnit4::class)
class NewRowCleanupTest {
    private val t = TestDatabase()

    @After
    fun tearDown() = t.close()

    @Test
    fun untouchedExerciseIsSoftDeletedAndQueuedForSync() = runTest {
        val id = t.exercises.createDefaultExercise("New exercise")

        assertTrue(t.exercises.discardIfUnused(id, "New exercise"))

        assertNull(t.exercises.observeExercise(id).first())
        assertTrue(t.db.exerciseDao().getAll().none { it.id == id })
        // The deletion goes up like any soft delete: the row is still pending for sync.
        assertTrue(t.db.syncDao().pendingEntries().any { it.tableName == "exercise" && it.rowId == id })
    }

    @Test
    fun exerciseIsKeptWhenRenamedChangedOrUsed() = runTest {
        val renamed = t.exercises.createDefaultExercise("Face pull")
        assertFalse(t.exercises.discardIfUnused(renamed, "New exercise"))

        val changed = t.exercises.createDefaultExercise("New exercise")
        t.exercises.updateExercise(t.exercises.observeExercise(changed).first()!!.copy(icon = ExerciseIcon.ROW))
        assertFalse(t.exercises.discardIfUnused(changed, "New exercise"))

        val inRoutine = t.exercises.createDefaultExercise("New exercise")
        val routine = t.routines.createRoutine("Pull")
        t.routines.addExercise(routine, inRoutine, 3, 8, 8, 90)
        assertFalse(t.exercises.discardIfUnused(inRoutine, "New exercise"))

        listOf(renamed, changed, inRoutine).forEach { assertTrue(t.exercises.observeExercise(it).first() != null) }
    }

    @Test
    fun loggedSetsAreCountedAndKeepTheExercise() = runTest {
        val program = t.programs.createProgram("P", ProgramType.GYM)
        val routine = t.routines.createRoutine("Pull")
        val exercise = t.exercises.createDefaultExercise("New exercise")
        assertEquals(0, t.exercises.countLoggedSets(exercise))

        val session = t.workouts.startSession(program, routine)
        t.workouts.logSet(session, exercise, 8, null)
        t.workouts.logSet(session, exercise, 7, null)
        assertEquals(2, t.exercises.countLoggedSets(exercise))

        // A deleted session no longer counts, but the exercise was logged once: it stays.
        t.history.deleteSession(session)
        assertEquals(0, t.exercises.countLoggedSets(exercise))
        assertFalse(t.exercises.discardIfUnused(exercise, "New exercise"))
    }

    @Test
    fun emptyProgramIsDiscardedAndNoLongerActive() = runTest {
        val id = t.programs.createProgram("New program", ProgramType.CALISTHENICS, activateIfNone = true)
        assertEquals(id, t.programs.observeActiveProgram().first()!!.program.id)

        assertTrue(t.programs.discardIfEmpty(id, "New program"))

        assertNull(t.programs.observeProgram(id).first())
        assertNull(t.programs.observeActiveProgram().first())
    }

    @Test
    fun programWithAStepTypeOrNameIsKept() = runTest {
        val withStep = t.programs.createProgram("New program", ProgramType.CALISTHENICS)
        t.programs.addCycleStep(withStep, null)
        val gym = t.programs.createProgram("New program", ProgramType.GYM)
        val named = t.programs.createProgram("Mine", ProgramType.CALISTHENICS)

        assertFalse(t.programs.discardIfEmpty(withStep, "New program"))
        assertFalse(t.programs.discardIfEmpty(gym, "New program"))
        assertFalse(t.programs.discardIfEmpty(named, "New program"))
    }

    @Test
    fun emptyRoutineIsDiscardedUnlessUsed() = runTest {
        val empty = t.routines.createRoutine("New routine")
        assertTrue(t.routines.discardIfEmpty(empty, "New routine"))
        assertNull(t.routines.observeRoutine(empty).first())

        val inCycle = t.routines.createRoutine("New routine")
        val program = t.programs.createProgram("P", ProgramType.CALISTHENICS)
        t.programs.addCycleStep(program, inCycle)
        assertFalse(t.routines.discardIfEmpty(inCycle, "New routine"))

        val withExercise = t.routines.createRoutine("New routine")
        t.routines.addExercise(withExercise, t.exercises.createDefaultExercise("Dips"), 3, 8, 8, 90)
        assertFalse(t.routines.discardIfEmpty(withExercise, "New routine"))
    }
}
