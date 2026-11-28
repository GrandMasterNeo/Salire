package org.piepmeyer.gauguin.grid

class GridNishioLogic(
    private val grid: Grid,
) : GridSolutionLogic {
    override fun isValidSolution(): Boolean =
        grid.isCompleteAssignment(grid.cells.map { cell ->
            cell.userValue ?: cell.possibles.singleOrNull()
        })

    override fun isSolutionCheckable(): Boolean =
        grid.cells.all { cell ->
            cell.isUserValueSet ||
                cell.possibles.size == 1
        } &&
            !grid.isSolved()

    override fun solveViaSolution() {
        grid.cells
            .filter { !it.isUserValueSet && it.possibles.size == 1 }
            .forEach { cell ->
                cell.setUserValueExtern(cell.possibles.first())
            }
    }
}
