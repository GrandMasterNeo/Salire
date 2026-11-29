package org.piepmeyer.gauguin.game.save

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

@Serializable
@OptIn(ExperimentalSerializationApi::class)
data class SavedGrid(
    @EncodeDefault
    val version: Int = 3,
    val variant: SavedGameVariant,
    val savedAtInMilliseconds: Long,
    val playTimeInMilliseconds: Long,
    val startedToBePlayed: Boolean,
    val description: String? = null,
    val difficulty: SavedGridDifficulty,
    val isActive: Boolean,
    val cells: List<SavedCell>,
    val selectedCellNumber: Int?,
    val invalidCellNumbers: List<Int>,
    @JsonNames("cheatedCellNumbers")
    val revealedCellNumbers: List<Int>,
    val cages: List<SavedCage>,
    val undoSteps: List<SavedUndoStep> = emptyList(),
    val puzzleId: String? = null,
    val deductionCompletionRecorded: Boolean = false,
) {
    fun toGrid(): Grid {
        val grid = Grid(variant.toVariant(), savedAtInMilliseconds, puzzleId ?: legacyPuzzleId(variant, cages, savedAtInMilliseconds))

        grid.isActive = isActive
        grid.playTime = playTimeInMilliseconds.milliseconds
        grid.startedToBePlayed = startedToBePlayed
        grid.deductionCompletionRecorded = deductionCompletionRecorded
        grid.description = description
        grid.difficulty = difficulty.toDifficulty()

        cells.forEach {
            val cell = grid.getCell(it.cellNumber)

            cell.userValue = it.userValue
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

    companion object {
        fun fromGrid(grid: Grid): SavedGrid {
            val savedCells =
                grid.cells.map {
                    SavedCell.fromCell(it)
                }
            val savedCages =
                grid.cages.map {
                    SavedCage.fromCage(it)
                }
            val savedUndoSteps =
                grid.undoSteps.map {
                    SavedUndoStep.fromUndoStep(it)
                }

            return SavedGrid(
                variant = SavedGameVariant.fromVariant(grid.variant),
                puzzleId = grid.puzzleId,
                savedAtInMilliseconds = System.currentTimeMillis(),
                playTimeInMilliseconds = grid.playTime.inWholeMilliseconds,
                startedToBePlayed = grid.startedToBePlayed,
                deductionCompletionRecorded = grid.deductionCompletionRecorded,
                description = grid.description,
                difficulty = SavedGridDifficulty.fromDifficulty(grid.difficulty),
                isActive = grid.isActive,
                cells = savedCells,
                selectedCellNumber = grid.selectedCell?.cellNumber,
                invalidCellNumbers = grid.invalidsHighlighted().map { it.cellNumber },
                revealedCellNumbers = grid.revealedCells().map { it.cellNumber },
                cages = savedCages,
                undoSteps = savedUndoSteps,
            )
        }
    }
}


internal fun legacyPuzzleId(variant: SavedGameVariant, cages: List<SavedCage>, timestamp: Long): String {
    val publicIdentity = "${variant.gridSize}|${variant.options.digitSetting}|${variant.options.showOperators}|$timestamp|$cages"
    return UUID.nameUUIDFromBytes(publicIdentity.toByteArray(Charsets.UTF_8)).toString()
}
