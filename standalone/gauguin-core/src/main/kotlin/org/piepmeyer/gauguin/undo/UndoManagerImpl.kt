package org.piepmeyer.gauguin.undo

import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCell

class UndoManagerImpl(
    private val gridHolder: () -> Grid,
) : UndoManager {
    private val listeners = mutableListOf<UndoListener>()
    private val redoSteps = ArrayDeque<List<UndoStep>>()

    private fun undoSteps() = gridHolder.invoke().undoSteps

    override fun addListener(listener: UndoListener) {
        listeners += listener
    }

    override fun clear() {
        undoSteps().clear()
        clearRedo()
    }

    override fun clearRedo() = redoSteps.clear()

    override fun saveUndo(
        cell: GridCell,
        batch: Boolean,
        deductionPlacement: Boolean,
    ) {
        clearRedo()
        undoSteps().add(UndoStep(cell, cell.userValue, cell.possibles, batch, deductionPlacement))
        listeners.forEach { it.undoStateChanged(true) }
    }

    override fun restoreUndo() {
        val undo = undoSteps()
        if (undo.isEmpty()) return
        val redo = mutableListOf<UndoStep>()
        do {
            val step = undo.removeAt(undo.lastIndex)
            redo += restore(step)
        } while (step.isBatch && undo.isNotEmpty())
        redoSteps.addLast(redo)
        if (undoSteps().isEmpty()) {
            listeners.forEach { it.undoStateChanged(false) }
        }
    }

    override fun undoPossible() = undoSteps().isNotEmpty()

    override fun restoreRedo() {
        val redo = redoSteps.removeLastOrNull() ?: return
        redo.asReversed().forEach { undoSteps().add(restore(it)) }
        listeners.forEach { it.undoStateChanged(true) }
    }

    override fun redoPossible() = redoSteps.isNotEmpty()

    private fun restore(step: UndoStep): UndoStep {
        val cell = step.cell
        val inverse = step.copy(userValue = cell.userValue, possibles = cell.possibles)
        cell.setUserValueIntern(step.userValue)
        cell.possibles = step.possibles
        cell.isLastModified = true
        return inverse
    }
}
