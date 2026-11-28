package org.piepmeyer.gauguin.game.save.v2

import kotlinx.serialization.Serializable
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.game.save.LEGACY_UNSET_VALUE
import org.piepmeyer.gauguin.undo.UndoStep

@Serializable
data class V2SavedUndoStep(
    val cellNumber: Int,
    val userValue: Int?,
    val possibles: Set<Int>,
    val isBatch: Boolean,
) {
    fun toUndoStep(grid: Grid) =
        UndoStep(
            cell = grid.cells[cellNumber],
            userValue = if (userValue == LEGACY_UNSET_VALUE) null else userValue,
            possibles = possibles,
            isBatch = isBatch,
        )
}
