package org.piepmeyer.gauguin.math

import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridCageAction.*

internal object CageArithmetic {
    val arithmeticOperators = listOf(ACTION_ADD, ACTION_MULTIPLY, ACTION_SUBTRACT, ACTION_DIVIDE)

    fun matches(action: GridCageAction, target: Int, values: IntArray): Boolean =
        when (action) {
            ACTION_NONE -> values.size == 1 && values[0] == target
            ACTION_SINGLE_ALL_POSSIBLES -> values.size == 1
            ACTION_ADD -> values.isNotEmpty() && values.sumOf { it.toLong() } == target.toLong()
            ACTION_MULTIPLY -> productMatches(values, target)
            ACTION_SUBTRACT -> values.size == 2 && kotlin.math.abs(values[0].toLong() - values[1]) == target.toLong()
            ACTION_DIVIDE -> values.size == 2 && divisionMatches(values[0], values[1], target)
        }

    private fun productMatches(values: IntArray, target: Int): Boolean {
        if (values.isEmpty()) return false
        if (values.any { it == 0 }) return target == 0
        // Nonzero integer factors cannot decrease the magnitude of the product.
        var product = 1L
        for (value in values) {
            product *= value
            if (product !in -2147483648L..2147483648L) return false
        }
        return product == target.toLong()
    }

    private fun divisionMatches(a: Int, b: Int, target: Int): Boolean =
        if (target == 0) {
            // Legacy zero-domain puzzles used this explicit convention.
            (a == 0).xor(b == 0)
        } else {
            a != 0 && b != 0 && (a.toLong() * target == b.toLong() || b.toLong() * target == a.toLong())
        }
}
