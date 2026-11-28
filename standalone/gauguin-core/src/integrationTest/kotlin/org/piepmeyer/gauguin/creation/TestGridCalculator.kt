package org.piepmeyer.gauguin.creation

import io.github.oshai.kotlinlogging.KotlinLogging
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant

private val logger = KotlinLogging.logger {}

class TestGridCalculator :
    FunSpec({
        test("bruteForce") {
            val creator =
                RandomCageGridCalculator(
                    GameVariant(
                        GridSize(4, 4),
                        GameOptionsVariant.createClassic(),
                    ),
                )
            val grid = creator.calculate()
            solveBruteForce(grid, 0) shouldBe 1
        }
    })

private fun solveBruteForce(
    grid: Grid,
    cellNumber: Int,
): Int {
    if (cellNumber == grid.gridSize.surfaceArea) {
        if (isValidSolution(grid)) {
            logger.info { "Found valid solution." }
            return 1
        }
        return 0
    }
    var solutions = 0
    val cell = grid.getCell(cellNumber)
    for (value in grid.variant.possibleDigits) {
        if (!grid.isUserValueUsedInSameColumn(cellNumber, value) &&
            !grid.isUserValueUsedInSameRow(cellNumber, value)
        ) {
            cell.setUserValueIntern(value)
            solutions += solveBruteForce(grid, cellNumber + 1)
        }
    }
    cell.setUserValueIntern(null)
    return solutions
}

private fun isValidSolution(grid: Grid): Boolean {
    var validSolution = true
    for (cell in grid.cells) {
        validSolution =
            validSolution &&
            !grid.isUserValueUsedInSameColumn(cell.cellNumber, cell.userValue!!)
        validSolution =
            validSolution &&
            !grid.isUserValueUsedInSameRow(cell.cellNumber, cell.userValue!!)
    }
    for (cage in grid.cages) {
        validSolution = validSolution && cage.isMathsCorrect()
    }
    return validSolution
}
