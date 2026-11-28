package org.piepmeyer.gauguin.grid

import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.math.CageArithmetic

class GridCage(
    val id: Int,
    private val showOperators: Boolean,
    val action: GridCageAction,
    val cageType: GridCageType,
) {
    var cells: List<GridCell> = mutableListOf()

    var result = 0

    val disclosedAction: GridCageAction?
        get() = action.takeIf { showOperators || cells.size == 1 }

    fun isDivideMathsCorrect(): Boolean = matchesUserValues(listOf(GridCageAction.ACTION_DIVIDE))

    fun isMathsCorrect(): Boolean =
        matchesUserValues(
            when {
                cells.size == 1 && action == GridCageAction.ACTION_SINGLE_ALL_POSSIBLES -> listOf(action)
                cells.size == 1 -> listOf(GridCageAction.ACTION_NONE)
                showOperators -> listOf(action)
                else -> CageArithmetic.arithmeticOperators
            },
        )

    private fun matchesUserValues(operators: List<GridCageAction>): Boolean {
        val values = cells.map { it.userValue ?: return false }.toIntArray()
        return operators.any { CageArithmetic.matches(it, result, values) }
    }

    fun isUserMathCorrect(): Boolean =
        if (cells.any { !it.isUserValueSet }) {
            true
        } else {
            isMathsCorrect()
        }

    fun addCell(cell: GridCell) {
        cells = cells + cell
        cell.cage = this
    }

    val numberOfCells: Int
        get() = cells.size

    fun getCell(cellNumber: Int): GridCell = cells[cellNumber]

    fun cageText(): String =
        if (showOperators) {
            result.toString() + action.operationDisplayName
        } else {
            result.toString()
        }

    companion object {
        fun createWithCells(
            id: Int,
            grid: Grid,
            action: GridCageAction,
            firstCell: GridCell,
            cageType: GridCageType,
        ): GridCage {
            val cage = GridCage(id, grid.options.showOperators, action, cageType)
            for (coordinate in cageType.coordinates) {
                val col = firstCell.column + coordinate.first
                val row = firstCell.row + coordinate.second
                cage.addCell(grid.getValidCellAt(row, col))
            }
            return cage
        }

        fun createWithSingleCellArithmetic(
            id: Int,
            grid: Grid,
            gridCell: GridCell,
            clue: Int,
        ): GridCage {
            val cage = GridCage(id, grid.options.showOperators, GridCageAction.ACTION_NONE, GridCageType.SINGLE)
            cage.result = clue
            cage.addCell(gridCell)

            return cage
        }
    }

    override fun toString(): String = "GridCage id=$id"
}
