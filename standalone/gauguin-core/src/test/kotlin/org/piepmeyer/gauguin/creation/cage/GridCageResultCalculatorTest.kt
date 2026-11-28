package org.piepmeyer.gauguin.creation.cage

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridCell

class GridCageResultCalculatorTest :
    FunSpec({

        test("divide with 1 cell throws exception") {
            val cage = GridCage(0, true, GridCageAction.ACTION_DIVIDE, mockk())

            cage.addCell(createCellWithValue(2))

            shouldThrow<IllegalStateException> {
                GridCageResultCalculator(cage).calculateResultFromAction()
            }
        }

        test("divide with 3 cells throws exception") {
            val cage = GridCage(0, true, GridCageAction.ACTION_DIVIDE, mockk())

            cage.addCell(createCellWithValue(2))
            cage.addCell(createCellWithValue(2))
            cage.addCell(createCellWithValue(2))

            shouldThrow<IllegalStateException> {
                GridCageResultCalculator(cage).calculateResultFromAction()
            }
        }

        test("non-integral division does not generate a truncated clue") {
            val cage = GridCage(0, true, GridCageAction.ACTION_DIVIDE, mockk())
            cage.addCell(createCellWithValue(5))
            cage.addCell(createCellWithValue(2))
            shouldThrow<ArithmeticException> { GridCageResultCalculator(cage).calculateResultFromAction() }
        }

        test("divide with 2 cells, cell sort a") {
            val cage = GridCage(0, true, GridCageAction.ACTION_DIVIDE, mockk())

            cage.addCell(createCellWithValue(10))
            cage.addCell(createCellWithValue(5))

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 2
        }

        test("divide with 2 cells, cell sort b") {
            val cage = GridCage(0, true, GridCageAction.ACTION_DIVIDE, mockk())

            cage.addCell(createCellWithValue(5))
            cage.addCell(createCellWithValue(10))

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 2
        }

        test("divide with one cell having value 0, cell sort a") {
            val cage = GridCage(0, true, GridCageAction.ACTION_DIVIDE, mockk())

            cage.addCell(createCellWithValue(0))
            cage.addCell(createCellWithValue(5))

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 0
        }

        test("divide with one cell having value 0, cell sort b") {
            val cage = GridCage(0, true, GridCageAction.ACTION_DIVIDE, mockk())

            cage.addCell(createCellWithValue(5))
            cage.addCell(createCellWithValue(0))

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 0
        }

        test("subtract with 1 cell throws exception") {
            val cage = GridCage(0, true, GridCageAction.ACTION_SUBTRACT, mockk())

            cage.addCell(createCellWithValue(2))

            shouldThrow<IllegalStateException> {
                GridCageResultCalculator(cage).calculateResultFromAction()
            }
        }

        test("subtract with 3 cells throws exception") {
            val cage = GridCage(0, true, GridCageAction.ACTION_SUBTRACT, mockk())

            cage.addCell(createCellWithValue(2))
            cage.addCell(createCellWithValue(2))
            cage.addCell(createCellWithValue(2))

            shouldThrow<IllegalStateException> {
                GridCageResultCalculator(cage).calculateResultFromAction()
            }
        }

        test("subtract with 2 cells, cell sort a") {
            val cage = GridCage(0, true, GridCageAction.ACTION_SUBTRACT, mockk())

            cage.addCell(createCellWithValue(10))
            cage.addCell(createCellWithValue(7))

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 3
        }

        test("subtract with 2 cells, cell sort b") {
            val cage = GridCage(0, true, GridCageAction.ACTION_SUBTRACT, mockk())

            cage.addCell(createCellWithValue(7))
            cage.addCell(createCellWithValue(10))

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 3
        }

        test("multiply with 2 cells") {
            val cage = GridCage(0, true, GridCageAction.ACTION_MULTIPLY, mockk())

            cage.addCell(createCellWithValue(2))
            cage.addCell(createCellWithValue(5))

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 10
        }

        test("multiply with 4 cells") {
            val cage = GridCage(0, true, GridCageAction.ACTION_MULTIPLY, mockk())

            cage.addCell(createCellWithValue(1))
            cage.addCell(createCellWithValue(2))
            cage.addCell(createCellWithValue(5))
            cage.addCell(createCellWithValue(3))

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 30
        }

        test("multiply 4, 5 and 10 in every positional order") {
            val permutations =
                listOf(
                    listOf(4, 5, 10),
                    listOf(4, 10, 5),
                    listOf(5, 4, 10),
                    listOf(5, 10, 4),
                    listOf(10, 4, 5),
                    listOf(10, 5, 4),
                )

            for (values in permutations) {
                val cage = GridCage(0, true, GridCageAction.ACTION_MULTIPLY, mockk())
                values.forEach { cage.addCell(createCellWithValue(it)) }

                GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 200
            }
        }

        test("multiply five cells without narrowing to a short") {
            val cage = GridCage(0, true, GridCageAction.ACTION_MULTIPLY, mockk())
            listOf(11, 10, 9, 8, 7).forEach { cage.addCell(createCellWithValue(it)) }

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 55_440
        }

        test("reject products outside the clue integer range") {
            for (values in listOf(listOf(65_536, 65_536), List(3) { Int.MAX_VALUE })) {
                val cage = GridCage(0, true, GridCageAction.ACTION_MULTIPLY, mockk())
                values.forEach { cage.addCell(createCellWithValue(it)) }

                shouldThrow<ArithmeticException> {
                    GridCageResultCalculator(cage).calculateResultFromAction()
                }
            }
        }

        test("a zero factor still gives zero when other factors overflow") {
            val cage = GridCage(0, true, GridCageAction.ACTION_MULTIPLY, mockk())
            (List(3) { Int.MAX_VALUE } + 0).forEach { cage.addCell(createCellWithValue(it)) }

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 0
        }

        test("reject sums and differences outside the clue integer range") {
            for ((action, second) in listOf(GridCageAction.ACTION_ADD to 1, GridCageAction.ACTION_SUBTRACT to -1)) {
                val cage = GridCage(0, true, action, mockk())
                cage.addCell(createCellWithValue(Int.MAX_VALUE))
                cage.addCell(createCellWithValue(second))

                shouldThrow<ArithmeticException> {
                    GridCageResultCalculator(cage).calculateResultFromAction()
                }
            }
        }

        test("addition with 2 cells") {
            val cage = GridCage(0, true, GridCageAction.ACTION_ADD, mockk())

            cage.addCell(createCellWithValue(2))
            cage.addCell(createCellWithValue(5))

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 7
        }

        test("addition with 4 cells") {
            val cage = GridCage(0, true, GridCageAction.ACTION_ADD, mockk())

            cage.addCell(createCellWithValue(1))
            cage.addCell(createCellWithValue(2))
            cage.addCell(createCellWithValue(5))
            cage.addCell(createCellWithValue(3))

            GridCageResultCalculator(cage).calculateResultFromAction() shouldBe 11
        }
    })

fun createCellWithValue(cellValue: Int): GridCell =
    mockk {
        every { cage = any() } just runs
        every { value } returns cellValue
    }
