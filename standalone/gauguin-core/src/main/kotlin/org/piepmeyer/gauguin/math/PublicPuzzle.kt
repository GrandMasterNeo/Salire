package org.piepmeyer.gauguin.math

import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridCageAction.ACTION_NONE
import org.piepmeyer.gauguin.grid.GridCageAction.ACTION_SINGLE_ALL_POSSIBLES
import java.util.Collections

/** Snapshot of the published rules. Its API carries neither entries, notes nor an answer. */
class PublicPuzzle private constructor(
    val width: Int,
    val height: Int,
    val digits: List<Int>,
    val cages: List<Cage>,
) {
    val size: Int get() = width * height

    class Cage internal constructor(val cells: List<Int>, val target: Int, val operators: List<GridCageAction>) {
        internal fun matches(values: IntArray): Boolean = operators.any { CageArithmetic.matches(it, target, values) }
    }

    fun isComplete(entries: List<Int?>): Boolean {
        if (entries.size != size) return false
        val rows = Array(height) { mutableSetOf<Int>() }
        val columns = Array(width) { mutableSetOf<Int>() }
        for ((index, entry) in entries.withIndex()) {
            if (entry == null || entry !in digits || !rows[index / width].add(entry) || !columns[index % width].add(entry)) {
                return false
            }
        }
        return cages.all { cage -> cage.matches(cage.cells.map { entries[it]!! }.toIntArray()) }
    }

    companion object {
        const val MAX_GENERATED_TARGET = 9_999

        fun fromGrid(grid: Grid): PublicPuzzle? {
            val width = grid.variant.width
            val height = grid.variant.height
            val digits = grid.variant.possibleDigits
            if (width <= 0 || height <= 0 || digits.size != maxOf(width, height)) return null
            val seen = BooleanArray(grid.cells.size)
            val cages = ArrayList<Cage>(grid.cages.size)
            for (cage in grid.cages) {
                if (cage.cells.isEmpty()) return null
                val indices = cage.cells.map { cell ->
                    val index = cell.cellNumber
                    if (grid.cells.getOrNull(index) !== cell || seen[index] || cell.cage !== cage) return null
                    seen[index] = true
                    index
                }
                val operators = when {
                    indices.size == 1 && cage.action == ACTION_SINGLE_ALL_POSSIBLES -> listOf(ACTION_SINGLE_ALL_POSSIBLES)
                    indices.size == 1 -> if (cage.action == ACTION_NONE) listOf(ACTION_NONE) else return null
                    grid.options.showOperators -> listOf(cage.action).filter { it in CageArithmetic.arithmeticOperators }
                    else -> CageArithmetic.arithmeticOperators
                }
                if (operators.isEmpty()) return null
                cages += Cage(Collections.unmodifiableList(indices), cage.result, Collections.unmodifiableList(operators))
            }
            if (!seen.all { it }) return null
            return PublicPuzzle(width, height, Collections.unmodifiableList(digits.sorted()), Collections.unmodifiableList(cages))
        }
    }
}
