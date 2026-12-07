package com.unityhub.app.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoRedoControllerTest {
    @Test
    fun undoAndRedoApplyTheSameBackendMutationInReverseOrder() = runBlocking {
        var value = "after"
        val history = UndoRedoController()
        history.record(
            UndoRedoMutation(
                label = "Service item notes",
                undo = { value = "before" },
                redo = { value = "after" }
            )
        )

        history.undo()
        assertEquals("before", value)
        assertFalse(history.canUndo)
        assertTrue(history.canRedo)

        history.redo()
        assertEquals("after", value)
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
        assertEquals("Redid: Service item notes", history.statusMessage)
    }

    @Test
    fun recordingANewChangeClearsTheRedoStack() = runBlocking {
        var value = 0
        val history = UndoRedoController()
        fun mutation(label: String, nextValue: Int) = UndoRedoMutation(
            label = label,
            undo = { value = nextValue - 1 },
            redo = { value = nextValue }
        )

        history.record(mutation("First change", 1))
        history.undo()
        assertTrue(history.canRedo)

        history.record(mutation("Replacement change", 2))
        assertFalse(history.canRedo)
        assertEquals("Recently changed: Replacement change", history.statusMessage)
    }

    @Test
    fun failedUndoKeepsTheEntryAvailableAndShowsFeedback() = runBlocking {
        val history = UndoRedoController()
        history.record(
            UndoRedoMutation(
                label = "Published announcement",
                undo = { error("Network unavailable") },
                redo = {}
            )
        )

        history.undo()

        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
        assertEquals("Network unavailable", history.errorMessage)
    }

    @Test
    fun overlappingEditInvalidatesHistoryInsteadOfCreatingAnUnsafeStack() = runBlocking {
        val undoStarted = CompletableDeferred<Unit>()
        val finishUndo = CompletableDeferred<Unit>()
        val history = UndoRedoController()
        history.record(
            UndoRedoMutation(
                label = "First change",
                undo = {
                    undoStarted.complete(Unit)
                    finishUndo.await()
                },
                redo = {}
            )
        )

        val undoJob = launch { history.undo() }
        undoStarted.await()
        history.record(
            UndoRedoMutation(
                label = "Overlapping edit",
                undo = {},
                redo = {}
            )
        )
        finishUndo.complete(Unit)
        undoJob.join()

        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
        assertTrue(history.errorMessage.contains("history was reset"))
    }

    @Test
    fun historyIsBoundedToTheConfiguredLimit() {
        val history = UndoRedoController(maxHistory = 2)
        repeat(3) { index ->
            history.record(
                UndoRedoMutation(
                    label = "Change ${index + 1}",
                    undo = {},
                    redo = {}
                )
            )
        }

        assertEquals(2, history.undoStack.size)
        assertEquals("Recently changed: Change 3", history.statusMessage)
    }
}
