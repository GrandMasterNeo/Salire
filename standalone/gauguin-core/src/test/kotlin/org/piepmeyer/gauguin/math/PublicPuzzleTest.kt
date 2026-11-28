package org.piepmeyer.gauguin.math

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.creation.cage.GridSingleCageCreator
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction.*
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant

class PublicPuzzleTest :
    FunSpec({
        test("completion validates entries without trusting either notes or a corrupted stored answer") {
            val grid = singletonGrid(11)
            for (cell in grid.cells) {
                cell.value = Int.MIN_VALUE
                cell.possibles = setOf(-50)
                cell.userValue = cell.cage().result
            }
            grid.isSolved() shouldBe true
            grid.getCell(0).userValue = null
            grid.isSolved() shouldBe false
            grid.getCell(0).userValue = Int.MIN_VALUE
            grid.isSolved() shouldBe false
            grid.getCell(0).userValue = 2
            grid.isSolved() shouldBe false
            grid.getCell(0).userValue = 1
            grid.getCell(0).cage = grid.getCell(1).cage
            grid.isSolved() shouldBe false
        }

        test("row, column, and cage constraints reject complete witness-matching boards") {
            val grid = singletonGrid(3)
            val valid = grid.cages.map { it.result }
            fun assign(values: List<Int>) {
                grid.cells.forEachIndexed { i, cell ->
                    cell.userValue = values[i]
                    cell.value = values[i]
                }
            }
            assign(listOf(1, 1, 3, 2, 3, 1, 3, 1, 2))
            grid.isSolved() shouldBe false
            assign(listOf(1, 2, 3, 1, 3, 2, 3, 1, 2))
            grid.isSolved() shouldBe false
            assign(valid.map { (it % 3) + 1 })
            grid.isSolved() shouldBe false
            assign(valid)
            grid.isSolved() shouldBe true
            grid.addCage(grid.cages.first())
            grid.isSolved() shouldBe false
        }

        test("exact search distinguishes all mathematical outcomes and budgets") {
            val grid = singletonGrid(3)
            grid.cells.forEach { it.value = -10 }
            val puzzle = PublicPuzzle.fromGrid(grid)!!
            val verifier = PuzzleVerifier()
            val unique = verifier.verify(puzzle) as PuzzleVerification.Unique
            unique.solution shouldBe grid.cages.map { it.result }
            puzzle.isComplete(unique.solution) shouldBe true
            grid.cages[1].result = 1
            verifier.verify(PublicPuzzle.fromGrid(grid)) shouldBe PuzzleVerification.Unsatisfiable
            val open = Grid(GameVariant(GridSize(3, 2), GameOptionsVariant.createClassic()))
            open.cells.forEach { cell ->
                open.addCage(GridCage(cell.cellNumber, true, ACTION_SINGLE_ALL_POSSIBLES, GridCageType.SINGLE).apply { addCell(cell) })
            }
            verifier.verify(PublicPuzzle.fromGrid(open)) shouldBe PuzzleVerification.Nonunique
            PuzzleVerifier(timeoutMillis = 0).verify(puzzle) shouldBe PuzzleVerification.TimedOut
            PuzzleVerifier(maxWork = 0).verify(puzzle) shouldBe PuzzleVerification.WorkLimit
            var state: PuzzleVerification? = null
            val job = Job()
            try {
                withContext(job) {
                    val canceled = PuzzleVerifier(nanoTime = { job.cancel(); 0 })
                    state = canceled.verify(puzzle)
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                // withContext propagates its canceled job even though the verifier returns a typed result.
            }
            state shouldBe PuzzleVerification.Canceled
            (verifier.verify(puzzle) is PuzzleVerification.Unique) shouldBe true
        }

        test("independent and legacy positional enumeration agree on every ordering of 4 times 5 times 10") {
            val grid = singletonGrid(11)
            val original = grid.cages
            val product = GridCage(0, true, ACTION_MULTIPLY, GridCageType.TRIPLE_HORIZONTAL).apply {
                result = 200
                grid.cells.take(3).forEach(::addCell)
            }
            grid.cages = listOf(product) + original.drop(3)
            val public = PublicPuzzle.fromGrid(grid)!!
            val independent = public.assignments(public.cages.first()).map { it.toList() }.toSet()
            val legacy = GridSingleCageCreator(grid.variant, product).possibleCombinations.map { it.toList() }.toSet()
            independent shouldBe legacy
            val permutations = listOf(listOf(4, 5, 10), listOf(4, 10, 5), listOf(5, 4, 10), listOf(5, 10, 4),
                listOf(10, 4, 5), listOf(10, 5, 4))
            permutations.all { it in independent } shouldBe true
        }

        test("a hidden operator does not become an extra puzzle constraint") {
            val options = GameOptionsVariant.createClassic().copy(showOperators = false)
            val grid = Grid(GameVariant(GridSize(3, 3), options))
            val cage = GridCage(0, false, ACTION_ADD, GridCageType.DOUBLE_HORIZONTAL).apply {
                result = 3
                grid.cells.take(2).forEach(::addCell)
            }
            grid.addCage(cage)
            grid.cells.drop(2).forEach { cell ->
                grid.addCage(GridCage(cell.cellNumber, false, ACTION_NONE, GridCageType.SINGLE).apply {
                    result = (cell.row + cell.column) % 3 + 1
                    addCell(cell)
                })
            }
            cage.disclosedAction shouldBe null
            val puzzle = PublicPuzzle.fromGrid(grid)!!
            puzzle.assignments(puzzle.cages.first()).map { it.toList() }.toSet() shouldBe
                setOf(listOf(1, 2), listOf(2, 1), listOf(1, 3), listOf(3, 1))
        }

        test("arithmetic rejects overflow and truncated division while honoring the legacy zero rule") {
            CageArithmetic.matches(ACTION_MULTIPLY, 0, intArrayOf(65536, 65536)) shouldBe false
            CageArithmetic.matches(ACTION_ADD, Int.MIN_VALUE, intArrayOf(Int.MAX_VALUE, 1)) shouldBe false
            CageArithmetic.matches(ACTION_SUBTRACT, 1, intArrayOf(Int.MIN_VALUE, Int.MAX_VALUE)) shouldBe false
            CageArithmetic.matches(ACTION_DIVIDE, 2, intArrayOf(5, 2)) shouldBe false
            CageArithmetic.matches(ACTION_DIVIDE, 3, intArrayOf(2, 6)) shouldBe true
            CageArithmetic.matches(ACTION_DIVIDE, 0, intArrayOf(0, 3)) shouldBe true
        }
    })

internal fun singletonGrid(size: Int): Grid {
    val grid = Grid(GameVariant(GridSize(size, size), GameOptionsVariant.createClassic()))
    for (cell in grid.cells) {
        grid.addCage(GridCage(cell.cellNumber, true, ACTION_NONE, GridCageType.SINGLE).apply {
            result = (cell.row + cell.column) % size + 1
            addCell(cell)
        })
    }
    return grid
}
