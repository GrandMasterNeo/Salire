package org.piepmeyer.gauguin.game.save.v1

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.piepmeyer.gauguin.game.save.SavedCage
import org.piepmeyer.gauguin.game.save.SavedCell
import org.piepmeyer.gauguin.game.save.SavedGrid
import org.piepmeyer.gauguin.game.save.SavedGridDifficulty
import org.piepmeyer.gauguin.game.save.SavedUndoStep
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.game.save.LEGACY_UNSET_VALUE

@Serializable
data class V1SavedGrid(
    val version: Int = 1,
    val variant: V1SavedGameVariant,
    val savedAtInMilliseconds: Long,
    val playTimeInMilliseconds: Long,
    val startedToBePlayed: Boolean,
    val description: String? = null,
    val isActive: Boolean,
    val cells: List<SavedCell>,
    val selectedCellNumber: Int?,
    val invalidCellNumbers: List<Int>,
    @SerialName("cheatedCellNumbers")
    val revealedCellNumbers: List<Int>,
    val cages: List<SavedCage>,
    val undoSteps: List<SavedUndoStep> = emptyList(),
) {
    fun toGrid(): Grid {
        val updatedSavedGrid =
            SavedGrid(
                variant = variant.toUpdatedSavedGameVariant(),
                savedAtInMilliseconds = savedAtInMilliseconds,
                playTimeInMilliseconds = playTimeInMilliseconds,
                startedToBePlayed = startedToBePlayed,
                description = description,
                difficulty = SavedGridDifficulty(),
                isActive = isActive,
                cells = cells,
                selectedCellNumber = selectedCellNumber,
                invalidCellNumbers = invalidCellNumbers,
                revealedCellNumbers = revealedCellNumbers,
                cages = cages,
                undoSteps = undoSteps,
            )

        val updatedCells = mutableListOf<SavedCell>()

        updatedSavedGrid.cells.forEach {
            updatedCells.add(it.copy(userValue = if (it.userValue == LEGACY_UNSET_VALUE) null else it.userValue))
        }

        val updatedUndoSteps = mutableListOf<SavedUndoStep>()

        updatedSavedGrid.undoSteps.forEach {
            updatedUndoSteps.add(it.copy(userValue = if (it.userValue == LEGACY_UNSET_VALUE) null else it.userValue))
        }

        return updatedSavedGrid.copy(cells = updatedCells, undoSteps = updatedUndoSteps).toGrid()
    }
}
