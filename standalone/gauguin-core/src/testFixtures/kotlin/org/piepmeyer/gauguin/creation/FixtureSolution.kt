package org.piepmeyer.gauguin.creation

import org.piepmeyer.gauguin.creation.cage.GridSingleCageCreator
import org.piepmeyer.gauguin.creation.dlx.DLX
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.math.PublicPuzzle

/** An offline test oracle. Use the legacy tuple enumerator and disclosed clues to find one feasible assignment. */
fun Grid.fixtureSolution(): List<Int> {
    val puzzle = checkNotNull(PublicPuzzle.fromGrid(this))
    val digits = puzzle.digits
    val cageCount = cages.size
    val fullRows = variant.width >= variant.height
    val rowOffset = cageCount + if (fullRows) 0 else variant.width * digits.size
    val columnOffset = cageCount + if (fullRows) variant.height * digits.size else 0
    val fullLines = if (variant.width == variant.height) variant.width + variant.height else minOf(variant.width, variant.height)
    val entries = IntArray(puzzle.size)
    val rows = cages.flatMapIndexed { index, cage ->
        GridSingleCageCreator(variant, cage).possibleCombinations.map { index to it }
    }
    val deadline = System.nanoTime() + 5_000_000_000L
    val exactCover = DLX(
        numberOfColumns = cageCount + (variant.width + variant.height) * digits.size,
        numberOfNodes = rows.sumOf { (_, values) -> 1 + 2 * values.size },
        solvetype = DLX.SolveType.ONE,
        primaryColumns = cageCount + fullLines * digits.size,
        checkpoint = { check(System.nanoTime() < deadline) { "Fixture solution search timed out" } },
    ) { chosen ->
        for (index in chosen) {
            val (cageIndex, values) = rows[index]
            cages[cageIndex].cells.forEachIndexed { i, cell -> entries[cell.cellNumber] = values[i] }
        }
    }
    rows.forEachIndexed { index, (cageIndex, values) ->
        exactCover.addNode(cageIndex, index)
        cages[cageIndex].cells.forEachIndexed { i, cell ->
            val digit = digits.indexOf(values[i])
            check(digit >= 0)
            exactCover.addNode(rowOffset + cell.row * digits.size + digit, index)
            exactCover.addNode(columnOffset + cell.column * digits.size + digit, index)
        }
    }
    check(exactCover.solve() == 1) { "Fixture has no solution" }
    return entries.toList().also { check(puzzle.isComplete(it)) { "Fixture answer violates a disclosed constraint" } }
}
