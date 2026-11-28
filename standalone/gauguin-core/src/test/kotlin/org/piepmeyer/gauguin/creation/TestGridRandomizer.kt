package org.piepmeyer.gauguin.creation

import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.shouldBe
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.GameOptionsVariant.Companion.createClassic
import org.piepmeyer.gauguin.options.GameVariant
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalKotest::class)
class TestGridRandomizer :
    FunSpec({
        context("digitsFromOneOn").config(timeout = 10.seconds) {

            val parameters = mutableListOf<Pair<Int, Int>>()

            for (width in 3..11) {
                for (height in 3..11) {
                    parameters += Pair(width, height)
                }
            }

            withData(
                parameters,
            ) { (width, heigth) ->
                val variant = GameVariant(GridSize(width, heigth), createClassic())
                val values = GridRandomizer(RandomPossibleDigitsShuffler(), variant).createGridValues()
                withClue("Invalid Latin grid for $variant") {
                    values.forEach { it shouldBeIn variant.possibleDigits }
                    values.toList().chunked(width).forEach { it.distinct().size shouldBe width }
                    for (column in 0 until width) {
                        (column until values.size step width).map { values[it] }.distinct().size shouldBe heigth
                    }
                }
            }
        }

        test("deterministic random number generator leads to deterministic grids") {
            val variant = GameVariant(GridSize(9, 9), createClassic())

            createSeededValues(variant).toList() shouldBe createSeededValues(variant).toList()
        }
    })

private fun createSeededValues(variant: GameVariant): IntArray {
    val random = SeedRandomizerMock(1)
    return GridRandomizer(RandomPossibleDigitsShuffler(random.random), variant).createGridValues()
}
