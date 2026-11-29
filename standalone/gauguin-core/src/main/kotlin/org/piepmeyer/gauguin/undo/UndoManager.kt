package org.piepmeyer.gauguin.undo

import org.piepmeyer.gauguin.grid.GridCell

interface UndoManager {
    fun addListener(listener: UndoListener)

    fun clear()

    fun clearRedo()

    fun saveUndo(
        cell: GridCell,
        batch: Boolean,
        deductionPlacement: Boolean = false,
    )

    fun restoreUndo()

    fun undoPossible(): Boolean

    fun restoreRedo()

    fun redoPossible(): Boolean
}
