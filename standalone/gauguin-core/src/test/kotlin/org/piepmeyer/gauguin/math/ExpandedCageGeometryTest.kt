package org.piepmeyer.gauguin.math

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import org.piepmeyer.gauguin.creation.cage.BorderInfo.Direction
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.creation.cage.GridCageTypeLookup
import org.piepmeyer.gauguin.game.save.SavedGrid
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant

class ExpandedCageGeometryTest : FunSpec({
    test("all 19 tetromino and 63 pentomino orientations are joined and complete") {
        for ((size, fixed, free) in listOf(Triple(4, 19, 5), Triple(5, 63, 12))) {
            val shapes = GridCageType.entries.filter { it.coordinates.size == size }
            shapes.size shouldBe fixed
            shapes.map { normalized(it.coordinates.toList()) }.distinct().size shouldBe fixed
            shapes.map { freeForm(it.coordinates.toList()) }.distinct().size shouldBe free
            for (shape in shapes) {
                val coordinates = shape.coordinates.toSet()
                val visited = mutableSetOf(0 to 0)
                repeat(size) {
                    visited += visited.toList().flatMap { (x, y) ->
                        listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1)
                    }.filter { it in coordinates }
                }
                visited shouldBe coordinates
                val horizontal = shape.borderInfos.sumOf {
                    when (it.direction) { Direction.LEFT -> -it.length; Direction.RIGHT -> it.length; else -> 0 }
                }
                val vertical = shape.borderInfos.sumOf {
                    when (it.direction) { Direction.UP -> -it.length; Direction.DOWN -> it.length; else -> 0 }
                }
                horizontal shouldBe 0
                vertical shouldBe 0
                val edgeCount = coordinates.sumOf { (x, y) ->
                    listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1).count { it !in coordinates }
                }
                shape.borderInfos.sumOf { it.length } shouldBe edgeCount
            }
        }
    }

    test("five-cell cages preserve ordered cells, legacy saves and independent positional arithmetic") {
        val variant = GameVariant(GridSize(5, 5), GameOptionsVariant.createClassic())
        val witness = List(25) { (it % 5 + it / 5) % 5 + 1 }
        val pentominoes = GridCageType.entries.filter { it.coordinates.size == 5 }
        val operations = listOf(GridCageAction.ACTION_ADD, GridCageAction.ACTION_MULTIPLY)
        val tuples = (0 until 3125).map { code ->
            List(5) { position -> (code / listOf(1, 5, 25, 125, 625)[position]) % 5 + 1 }
        }
        for (type in pentominoes) for (operation in operations) {
            val grid = Grid(variant)
            val anchor = grid.getCell(-type.coordinates.minOf { it.first })
            val cage = GridCage.createWithCells(0, grid, operation, anchor, type)
            cage.result = arithmeticResult(operation, cage.cells.map { witness[it.cellNumber] })
            grid.addCage(cage)
            for (cell in grid.cells.filter { !it.cellInAnyCage() }) {
                grid.addCage(GridCage.createWithSingleCellArithmetic(grid.cages.size, grid, cell, witness[cell.cellNumber]))
            }
            GridCageTypeLookup(grid, cage.cells).lookupType() shouldBe type
            val restored = Json.decodeFromString<SavedGrid>(Json.encodeToString(SavedGrid.serializer(), SavedGrid.fromGrid(grid))).toGrid()
            restored.cages.first().cageType shouldBe type
            restored.cages.first().cells.map { it.cellNumber } shouldBe cage.cells.map { it.cellNumber }
            val puzzle = checkNotNull(PublicPuzzle.fromGrid(restored))
            puzzle.isComplete(witness) shouldBe true
            PuzzleVerifier().verify(puzzle) shouldBe PuzzleVerification.Unique
            val assignment = puzzle.cages.first()
            val positional = puzzle.assignments(assignment).map(IntArray::toList).toSet()
            val expected = tuples.filter { values ->
                arithmeticResult(operation, values) == assignment.target && assignment.cells.indices.all { i ->
                    (i + 1 until 5).none { j ->
                        values[i] == values[j] && (cage.cells[i].row == cage.cells[j].row || cage.cells[i].column == cage.cells[j].column)
                    }
                }
            }.toSet()
            check(positional == expected) { "Positional assignments differ for ${type.name} with ${operation.name}" }
        }
    }
})

private fun arithmeticResult(operation: GridCageAction, values: List<Int>): Int =
    if (operation == GridCageAction.ACTION_ADD) values.sum() else values.reduce(Int::times)

private fun normalized(coords: List<Pair<Int, Int>>): String {
    val x0 = coords.minOf { it.first }
    val y0 = coords.minOf { it.second }
    return coords.map { (x, y) -> (x - x0) to (y - y0) }.sortedWith(compareBy({ it.first }, { it.second })).toString()
}

private fun freeForm(coords: List<Pair<Int, Int>>): String =
    listOf(-1, 1).flatMap { xDir ->
        listOf(-1, 1).flatMap { yDir ->
            listOf(
                normalized(coords.map { (x, y) -> x * xDir to y * yDir }),
                normalized(coords.map { (x, y) -> y * xDir to x * yDir }),
            )
        }
    }.min()
