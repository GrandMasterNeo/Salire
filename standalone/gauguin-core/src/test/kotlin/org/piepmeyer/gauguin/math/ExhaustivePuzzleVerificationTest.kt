package org.piepmeyer.gauguin.math

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction.*
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant
import kotlin.math.abs

class ExhaustivePuzzleVerificationTest :
    FunSpec({
        test("bounded exact counting agrees with exhaustive small-board enumeration") {
            val verifier = PuzzleVerifier()
            val classifiedCounts = mutableSetOf<Int>()
            for ((width, height) in listOf(3 to 2, 2 to 3, 3 to 3)) {
                for (showOperators in listOf(true, false)) {
                    for (targets in listOf(listOf(3, 2, 4), listOf(3, 3, 4), listOf(2, 6, 5), listOf(9, 2, 4))) {
                        val options = GameOptionsVariant.createClassic().copy(showOperators = showOperators)
                        val grid = Grid(GameVariant(GridSize(width, height), options))
                        val first = GridCage(0, showOperators, ACTION_MULTIPLY, GridCageType.DOUBLE_HORIZONTAL)
                        first.result = targets[1]
                        grid.cells.take(2).forEach(first::addCell)
                        grid.addCage(first)

                        val unique = GridCage(1, showOperators, ACTION_NONE, GridCageType.SINGLE)
                        unique.result = targets[0]
                        unique.addCell(grid.cells[2])
                        grid.addCage(unique)

                        val sum = GridCage(2, showOperators, ACTION_ADD, GridCageType.DOUBLE_HORIZONTAL)
                        sum.result = targets[2]
                        grid.cells.subList(3, 5).forEach(sum::addCell)
                        grid.addCage(sum)

                        grid.cells.drop(5).forEach { cell ->
                            grid.addCage(GridCage(cell.cellNumber, showOperators, ACTION_SINGLE_ALL_POSSIBLES, GridCageType.SINGLE).apply {
                                addCell(cell)
                            })
                        }

                        val expected = exhaustiveSolutions(width, height, targets, showOperators)
                        val puzzle = checkNotNull(PublicPuzzle.fromGrid(grid))
                        val result = verifier.verify(puzzle)
                        classifiedCounts += expected.size.coerceAtMost(2)
                        when (expected.size) {
                            0 -> result shouldBe PuzzleVerification.Unsatisfiable
                            1 -> {
                                result shouldBe PuzzleVerification.Unique
                                val disclosed = grid.cells.indices.map { verifier.revealValue(puzzle, it) }
                                disclosed shouldBe expected.single()
                                puzzle.isComplete(disclosed) shouldBe true
                            }
                            else -> result shouldBe PuzzleVerification.Nonunique
                        }
                    }
                }
            }
            classifiedCounts shouldBe setOf(0, 1, 2)
        }
    })

private fun exhaustiveSolutions(width: Int, height: Int, targets: List<Int>, showOperators: Boolean): List<List<Int>> {
    val entries = IntArray(width * height)
    val found = mutableListOf<List<Int>>()

    fun hiddenMatch(a: Int, b: Int, target: Int): Boolean =
        a + b == target || a * b == target || abs(a - b) == target ||
            (maxOf(a, b) % minOf(a, b) == 0 && maxOf(a, b) / minOf(a, b) == target)

    fun visit(index: Int) {
        if (index == entries.size) {
            val first = if (showOperators) entries[0] * entries[1] == targets[1] else hiddenMatch(entries[0], entries[1], targets[1])
            val second = if (showOperators) entries[3] + entries[4] == targets[2] else hiddenMatch(entries[3], entries[4], targets[2])
            if (first && second && entries[2] == targets[0]) found += entries.toList()
            return
        }
        for (digit in 1..maxOf(width, height)) {
            if ((0 until index).any { prior ->
                    entries[prior] == digit && (prior / width == index / width || prior % width == index % width)
                }
            ) continue
            entries[index] = digit
            visit(index + 1)
        }
    }

    visit(0)
    return found
}
