package org.piepmeyer.gauguin.creation.cage

import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction
import kotlin.math.max
import kotlin.math.min

class GridCageResultCalculator(
    private val cage: GridCage,
) {
    fun calculateResultFromAction(): Int {
        if (cage.action == GridCageAction.ACTION_DIVIDE || cage.action == GridCageAction.ACTION_SUBTRACT) {
            check(cage.cells.size == 2) {
                "Each cage with action ${cage.action} is required to have exactly 2 cells, but ${cage.cells.size} were found."
            }
        }

        if (cage.action == GridCageAction.ACTION_ADD) {
            val sum = cage.cells.fold(0L) { total, cell -> Math.addExact(total, cell.value.toLong()) }
            return Math.toIntExact(sum)
        }

        if (cage.action == GridCageAction.ACTION_MULTIPLY) {
            if (cage.cells.any { it.value == 0 }) return 0
            val product = cage.cells.fold(1L) { total, cell -> Math.multiplyExact(total, cell.value.toLong()) }
            return Math.toIntExact(product)
        }

        val higher = max(cage.cells[0].value, cage.cells[1].value)
        val lower = min(cage.cells[0].value, cage.cells[1].value)

        return if (cage.action == GridCageAction.ACTION_DIVIDE) {
            if (lower == 0) {
                return 0
            }
            if (higher % lower != 0) throw ArithmeticException("Division clue requires an exact integer quotient")
            higher / lower
        } else {
            Math.toIntExact(higher.toLong() - lower)
        }
    }
}
