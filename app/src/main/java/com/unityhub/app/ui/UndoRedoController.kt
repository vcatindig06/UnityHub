package com.unityhub.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException

/**
 * One in-memory undo/redo history for the currently open editor.
 *
 * Only record a mutation after its backend write has succeeded. A failed
 * undo/redo leaves the entry on its original stack so it can be retried.
 */
internal data class UndoRedoMutation(
    val label: String,
    val undo: suspend () -> Unit,
    val redo: suspend () -> Unit
)

internal class UndoRedoController(
    private val maxHistory: Int = 20
) {
    init {
        require(maxHistory > 0)
    }

    var undoStack by mutableStateOf<List<UndoRedoMutation>>(emptyList())
        private set
    var redoStack by mutableStateOf<List<UndoRedoMutation>>(emptyList())
        private set
    var isBusy by mutableStateOf(false)
        private set
    var statusMessage by mutableStateOf("")
        private set
    var errorMessage by mutableStateOf("")
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty() && !isBusy
    val canRedo: Boolean get() = redoStack.isNotEmpty() && !isBusy
    val hasHistory: Boolean get() = undoStack.isNotEmpty() || redoStack.isNotEmpty()

    private var historyChangedDuringOperation = false

    fun record(mutation: UndoRedoMutation) {
        if (isBusy) {
            // A concurrent editor write makes the in-flight inverse's ordering
            // ambiguous. Drop history rather than offering an unsafe reversal.
            historyChangedDuringOperation = true
            undoStack = emptyList()
            redoStack = emptyList()
            statusMessage = "Recently changed: ${mutation.label}"
            errorMessage = "Undo history was reset because another edit finished during Undo or Redo."
            return
        }
        undoStack = (undoStack + mutation).takeLast(maxHistory)
        redoStack = emptyList()
        statusMessage = "Recently changed: ${mutation.label}"
        errorMessage = ""
    }

    suspend fun undo() {
        val mutation = undoStack.lastOrNull() ?: return
        if (isBusy) return
        isBusy = true
        historyChangedDuringOperation = false
        errorMessage = ""
        try {
            mutation.undo()
            if (!historyChangedDuringOperation) {
                undoStack = undoStack.dropLast(1)
                redoStack = (redoStack + mutation).takeLast(maxHistory)
                statusMessage = "Undid: ${mutation.label}"
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            errorMessage = failure.message ?: "Could not undo this change. Try again."
        } finally {
            isBusy = false
        }
    }

    suspend fun redo() {
        val mutation = redoStack.lastOrNull() ?: return
        if (isBusy) return
        isBusy = true
        historyChangedDuringOperation = false
        errorMessage = ""
        try {
            mutation.redo()
            if (!historyChangedDuringOperation) {
                redoStack = redoStack.dropLast(1)
                undoStack = (undoStack + mutation).takeLast(maxHistory)
                statusMessage = "Redid: ${mutation.label}"
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            errorMessage = failure.message ?: "Could not redo this change. Try again."
        } finally {
            isBusy = false
        }
    }
}
