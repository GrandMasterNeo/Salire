package org.piepmeyer.gauguin.creation.cage

import org.piepmeyer.gauguin.grid.GridCageAction
import kotlin.math.max
import kotlin.math.min

class GridCageResultCalculator(
    private val action: GridCageAction,
    private val values: List<Int>,
) {
    fun calculateResultFromAction(): Int {
        if (action == GridCageAction.ACTION_DIVIDE || action == GridCageAction.ACTION_SUBTRACT) {
            check(values.size == 2) {
                "Each cage with action $action is required to have exactly 2 cells, but ${values.size} were found."
            }
        }

        if (action == GridCageAction.ACTION_ADD) {
            val sum = values.fold(0L) { total, value -> Math.addExact(total, value.toLong()) }
            return Math.toIntExact(sum)
        }

        if (action == GridCageAction.ACTION_MULTIPLY) {
            if (0 in values) return 0
            val product = values.fold(1L) { total, value -> Math.multiplyExact(total, value.toLong()) }
            return Math.toIntExact(product)
        }

        val higher = max(values[0], values[1])
        val lower = min(values[0], values[1])

        return if (action == GridCageAction.ACTION_DIVIDE) {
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
