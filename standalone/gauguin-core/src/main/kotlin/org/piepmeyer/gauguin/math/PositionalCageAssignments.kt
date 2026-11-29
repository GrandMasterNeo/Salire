package org.piepmeyer.gauguin.math

import org.piepmeyer.gauguin.grid.GridCageAction.ACTION_MULTIPLY
import org.piepmeyer.gauguin.grid.GridCageAction.ACTION_NONE

/** Request-local positional enumeration, independent of the legacy candidate creators. */
internal fun PublicPuzzle.assignments(
    cage: PublicPuzzle.Cage,
    checkpoint: () -> Unit = {},
    onAssignment: () -> Unit = {},
): List<IntArray> {
    if (cage.operators == listOf(ACTION_NONE)) {
        return if (cage.target in digits) listOf(intArrayOf(cage.target)) else emptyList()
    }
    val positions = cage.cells
    val values = IntArray(positions.size)
    val output = mutableListOf<IntArray>()
    val positiveProduct = digits.first() > 0 && cage.operators == listOf(ACTION_MULTIPLY)

    fun visit(index: Int, remainingProduct: Int) {
        checkpoint()
        if (index == positions.size) {
            if (cage.matches(values)) {
                onAssignment()
                output += values.copyOf()
            }
            return
        }
        val position = positions[index]
        for (value in digits) {
            if (positiveProduct && (remainingProduct <= 0 || remainingProduct % value != 0)) continue
            if ((0 until index).any {
                    values[it] == value &&
                        (positions[it] / width == position / width || positions[it] % width == position % width)
                }
            ) continue
            values[index] = value
            visit(index + 1, if (positiveProduct) remainingProduct / value else remainingProduct)
        }
    }

    visit(0, cage.target)
    return output
}
