package org.piepmeyer.gauguin.game.save.v2

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.piepmeyer.gauguin.game.save.LEGACY_UNSET_VALUE
import org.piepmeyer.gauguin.game.save.SavedCage
import org.piepmeyer.gauguin.game.save.SavedGameVariant
import org.piepmeyer.gauguin.game.save.SavedGridDifficulty
import org.piepmeyer.gauguin.game.save.legacyPuzzleId
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import kotlin.time.Duration.Companion.milliseconds

@Serializable
@OptIn(ExperimentalSerializationApi::class)
data class V2SavedGrid(
    @EncodeDefault
    val version: Int = 3,
    val variant: SavedGameVariant,
    val savedAtInMilliseconds: Long,
    val playTimeInMilliseconds: Long,
    val startedToBePlayed: Boolean,
    val description: String? = null,
    val difficulty: SavedGridDifficulty,
    val isActive: Boolean,
    val cells: List<V2SavedCell>,
    val selectedCellNumber: Int?,
    val invalidCellNumbers: List<Int>,
    @SerialName("cheatedCellNumbers")
    val revealedCellNumbers: List<Int>,
    val cages: List<SavedCage>,
    val undoSteps: List<V2SavedUndoStep> = emptyList(),
) {
    fun toGrid(): Grid {
        val grid = Grid(variant.toVariant(), savedAtInMilliseconds, legacyPuzzleId(variant, cages, savedAtInMilliseconds))

        grid.isActive = isActive
        grid.playTime = playTimeInMilliseconds.milliseconds
        grid.startedToBePlayed = startedToBePlayed
        grid.description = description
        grid.difficulty = difficulty.toDifficulty()

        cells.forEach {
            val cell = grid.getCell(it.cellNumber)

            cell.userValue = if (it.userValue == LEGACY_UNSET_VALUE) null else it.userValue
            cell.possibles = it.possibles
        }

        invalidCellNumbers.forEach {
            grid.getCell(it).isInvalidHighlight = true
        }

        revealedCellNumbers.forEach {
            grid.getCell(it).isRevealed = true
        }

        grid.cages =
            cages.map {
                val cage = GridCage(it.id, grid.options.showOperators, it.action, it.type)

                cage.result = it.result
                it.cellNumbers.forEach { cellNumber -> cage.addCell(grid.getCell(cellNumber)) }

                cage
            }

        if (!grid.isSolved()) {
            selectedCellNumber?.let {
                grid.getCell(it).isSelected = true
                grid.selectedCell = grid.getCell(it)
            }
        }

        grid.undoSteps.addAll(undoSteps.map { it.toUndoStep(grid) })

        return grid
    }
}
