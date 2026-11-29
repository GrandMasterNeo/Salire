package org.piepmeyer.gauguin.creation

import org.piepmeyer.gauguin.RandomSingleton
import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.creation.cage.CageRepertoire
import org.piepmeyer.gauguin.creation.cage.GridCageCreator
import org.piepmeyer.gauguin.creation.cage.incorporateCageArithmetic
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.options.GameVariant
import kotlin.time.measureTimedValue

class GridCreator(
    private val variant: GameVariant,
    private val randomizer: Randomizer = RandomSingleton.instance,
    private val shuffler: PossibleDigitsShuffler = RandomPossibleDigitsShuffler(randomizer.random()),
    private val repertoire: CageRepertoire = CageRepertoire.Existing,
    private val arithmeticRandomizer: Randomizer? = null,
) {
    fun createRandomizedGridWithCages(
        timings: GenerationStageTimings? = null,
        checkCanceled: () -> Unit = {},
    ): Grid {
        val (witness, numericalTime) = measureTimedValue { GridRandomizer(shuffler, variant).createGridValues(checkCanceled) }
        timings?.numerical = numericalTime
        val (layout, geometryTime) = measureTimedValue {
            GridCageCreator(randomizer, variant.gridSize, variant.options.singleCageUsage, witness, repertoire)
                .createLayout(checkCanceled)
        }
        timings?.apply {
            geometry = geometryTime
            this.layout = layout
        }
        val (grid, arithmeticTime) = measureTimedValue {
            incorporateCageArithmetic(
                variant, layout, witness, arithmeticRandomizer ?: SeededGenerationRandomizer(randomizer.random().nextLong()),
                checkCanceled,
            )
        }
        timings?.arithmetic = arithmeticTime
        return grid
    }
}
