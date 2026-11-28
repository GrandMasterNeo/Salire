package org.piepmeyer.gauguin.creation.cage

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.piepmeyer.gauguin.grid.GridCageAction

class GridCageResultCalculatorTest :
    FunSpec({

        test("divide with 1 cell throws exception") {
            val action = GridCageAction.ACTION_DIVIDE
            val values = listOf(2)

            shouldThrow<IllegalStateException> {
                GridCageResultCalculator(action, values).calculateResultFromAction()
            }
        }

        test("divide with 3 cells throws exception") {
            val action = GridCageAction.ACTION_DIVIDE
            val values = listOf(2, 2, 2)

            shouldThrow<IllegalStateException> {
                GridCageResultCalculator(action, values).calculateResultFromAction()
            }
        }

        test("non-integral division does not generate a truncated clue") {
            val action = GridCageAction.ACTION_DIVIDE
            val values = listOf(5, 2)
            shouldThrow<ArithmeticException> { GridCageResultCalculator(action, values).calculateResultFromAction() }
        }

        test("divide with 2 cells, cell sort a") {
            val action = GridCageAction.ACTION_DIVIDE
            val values = listOf(10, 5)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 2
        }

        test("divide with 2 cells, cell sort b") {
            val action = GridCageAction.ACTION_DIVIDE
            val values = listOf(5, 10)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 2
        }

        test("divide with one cell having value 0, cell sort a") {
            val action = GridCageAction.ACTION_DIVIDE
            val values = listOf(0, 5)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 0
        }

        test("divide with one cell having value 0, cell sort b") {
            val action = GridCageAction.ACTION_DIVIDE
            val values = listOf(5, 0)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 0
        }

        test("subtract with 1 cell throws exception") {
            val action = GridCageAction.ACTION_SUBTRACT
            val values = listOf(2)

            shouldThrow<IllegalStateException> {
                GridCageResultCalculator(action, values).calculateResultFromAction()
            }
        }

        test("subtract with 3 cells throws exception") {
            val action = GridCageAction.ACTION_SUBTRACT
            val values = listOf(2, 2, 2)

            shouldThrow<IllegalStateException> {
                GridCageResultCalculator(action, values).calculateResultFromAction()
            }
        }

        test("subtract with 2 cells, cell sort a") {
            val action = GridCageAction.ACTION_SUBTRACT
            val values = listOf(10, 7)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 3
        }

        test("subtract with 2 cells, cell sort b") {
            val action = GridCageAction.ACTION_SUBTRACT
            val values = listOf(7, 10)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 3
        }

        test("multiply with 2 cells") {
            val action = GridCageAction.ACTION_MULTIPLY
            val values = listOf(2, 5)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 10
        }

        test("multiply with 4 cells") {
            val action = GridCageAction.ACTION_MULTIPLY
            val values = listOf(1, 2, 5, 3)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 30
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
                val action = GridCageAction.ACTION_MULTIPLY

                GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 200
            }
        }

        test("multiply five cells without narrowing to a short") {
            val action = GridCageAction.ACTION_MULTIPLY
            val values = listOf(11, 10, 9, 8, 7)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 55_440
        }

        test("reject products outside the clue integer range") {
            for (values in listOf(listOf(65_536, 65_536), List(3) { Int.MAX_VALUE })) {
                val action = GridCageAction.ACTION_MULTIPLY

                shouldThrow<ArithmeticException> {
                    GridCageResultCalculator(action, values).calculateResultFromAction()
                }
            }
        }

        test("a zero factor still gives zero when other factors overflow") {
            val action = GridCageAction.ACTION_MULTIPLY
            val values = (List(3) { Int.MAX_VALUE } + 0)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 0
        }

        test("reject sums and differences outside the clue integer range") {
            for ((action, second) in listOf(GridCageAction.ACTION_ADD to 1, GridCageAction.ACTION_SUBTRACT to -1)) {
                val action = action
                val values = listOf(Int.MAX_VALUE, second)

                shouldThrow<ArithmeticException> {
                    GridCageResultCalculator(action, values).calculateResultFromAction()
                }
            }
        }

        test("addition with 2 cells") {
            val action = GridCageAction.ACTION_ADD
            val values = listOf(2, 5)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 7
        }

        test("addition with 4 cells") {
            val action = GridCageAction.ACTION_ADD
            val values = listOf(1, 2, 5, 3)

            GridCageResultCalculator(action, values).calculateResultFromAction() shouldBe 11
        }
    })
