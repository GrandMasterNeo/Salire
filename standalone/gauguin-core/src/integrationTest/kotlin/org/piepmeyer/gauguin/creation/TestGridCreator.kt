package org.piepmeyer.gauguin.creation

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.DifficultySetting
import org.piepmeyer.gauguin.options.DigitSetting
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant
import org.piepmeyer.gauguin.options.GridCageOperation
import org.piepmeyer.gauguin.options.NumeralSystem
import org.piepmeyer.gauguin.options.SingleCageUsage

class TestGridCreator :
    FunSpec({
        test("3x3GridCreationWithoutRandomValues") {
            val creator =
                GridCreator(
                    GameVariant(
                        GridSize(3, 3),
                        GameOptionsVariant(
                            true,
                            GridCageOperation.OPERATIONS_ALL,
                            DigitSetting.FIRST_DIGIT_ONE,
                            DifficultySetting.all(),
                            SingleCageUsage.FIXED_NUMBER,
                            NumeralSystem.Decimal,
                        ),
                    ),
                    OnlyZeroRandomizerMock(),
                    ShufflerStub(),
                )

            val grid = creator.createRandomizedGridWithCages()

            grid.isCompleteAssignment(listOf(1, 2, 3, 2, 3, 1, 3, 1, 2)) shouldBe true
        }

        test("seeded generator defaults share deterministic random stream") {
            val variant = GameVariant(
                GridSize(10, 10),
                GameOptionsVariant.createClassic(),
            )
            val first = RandomCageGridCalculator(variant, SeedRandomizerMock(0)).calculate()
            val second = RandomCageGridCalculator(variant, SeedRandomizerMock(0)).calculate()
            first.toString() shouldBe second.toString()
        }

        test("deterministic random number generator leads to deterministic grids") {
            val variant =
                GameVariant(
                    GridSize(10, 10),
                    GameOptionsVariant.createClassic(),
                )

            val gridOne = calculateGrid(variant)
            val gridTwo = calculateGrid(variant)

            gridOne.toString() shouldBe gridTwo.toString()
        }
    })

private suspend fun calculateGrid(variant: GameVariant): Grid {
    val randomizer = SeedRandomizerMock(1)

    val creator =
        RandomCageGridCalculator(
            variant,
            randomizer,
            RandomPossibleDigitsShuffler(randomizer.random),
        )

    return creator.calculate()
}
