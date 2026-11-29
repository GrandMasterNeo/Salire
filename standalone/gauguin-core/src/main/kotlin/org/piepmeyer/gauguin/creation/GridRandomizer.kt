package org.piepmeyer.gauguin.creation

import org.piepmeyer.gauguin.options.GameVariant

class GridRandomizer(
    private val shuffler: PossibleDigitsShuffler,
    private val variant: GameVariant,
) {
    private enum class FillMode {
        HORIZONTAL,
        VERTICAL,
    }

    private val fillMode =
        if (variant.gridSize.height > variant.gridSize.width) {
            FillMode.VERTICAL
        } else {
            FillMode.HORIZONTAL
        }

    fun createGridValues(checkCanceled: () -> Unit = {}): IntArray {
        val values = IntArray(variant.surfaceArea) { Int.MAX_VALUE }
        check(createCells(0, 0, values, checkCanceled)) { "Could not construct a Latin grid" }
        return values
    }

    private fun createCells(
        column: Int,
        row: Int,
        values: IntArray,
        checkCanceled: () -> Unit,
    ): Boolean {
        checkCanceled()
        if (column == variant.gridSize.width ||
            row == variant.gridSize.height
        ) {
            return true
        }
        val cellNumber = column + row * variant.width
        val possibleDigits = getShuffledPossibleDigits(cellNumber, values)

        for (digit in possibleDigits) {
            values[cellNumber] = digit
            var nextRow = row
            var nextColumn = column
            if (fillMode == FillMode.HORIZONTAL) {
                nextColumn++
                if (nextColumn == variant.gridSize.width) {
                    nextColumn = 0
                    nextRow++
                }
            } else {
                nextRow++
                if (nextRow == variant.gridSize.height) {
                    nextRow = 0
                    nextColumn++
                }
            }
            if (createCells(nextColumn, nextRow, values, checkCanceled)) {
                return true
            }
        }
        values[cellNumber] = Int.MAX_VALUE
        return false
    }

    private fun getShuffledPossibleDigits(
        cellNumber: Int,
        values: IntArray,
    ): List<Int> {
        val possibleDigits =
            if (cellNumber == 0) {
                variant.possibleDigits
            } else {
                variant.possibleDigits
                    .filter { digit ->
                        val rowStart = cellNumber - cellNumber % variant.width
                        val columnStart = cellNumber % variant.width
                        (rowStart until rowStart + variant.width).none { it != cellNumber && values[it] == digit } &&
                            (columnStart until values.size step variant.width).none { it != cellNumber && values[it] == digit }
                    }.toSet()
            }

        return if (possibleDigits.isEmpty()) {
            emptyList()
        } else {
            shuffler.shufflePossibleDigits(possibleDigits)
        }
    }
}
