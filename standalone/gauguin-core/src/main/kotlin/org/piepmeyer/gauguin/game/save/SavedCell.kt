package org.piepmeyer.gauguin.game.save

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import org.piepmeyer.gauguin.grid.GridCell

internal const val LEGACY_UNSET_VALUE = Int.MAX_VALUE

@Serializable
data class SavedCell(
    val cellNumber: Int,
    val row: Int,
    val column: Int,
    val userValue: Int?,
    val possibles: Set<Int>,
    @SerialName("value") private val legacyValue: JsonElement? = null,
) {
    companion object {
        fun fromCell(cell: GridCell): SavedCell =
            SavedCell(
                cellNumber = cell.cellNumber,
                row = cell.row,
                column = cell.column,
                userValue = cell.userValue,
                possibles = cell.possibles,
            )
    }
}
