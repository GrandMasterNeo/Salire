package org.piepmeyer.gauguin.creation

import io.github.oshai.kotlinlogging.KotlinLogging
import org.piepmeyer.gauguin.RandomSingleton
import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.creation.cage.GridCageCreator
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.options.GameVariant

private val logger = KotlinLogging.logger {}

class GridCreator(
    private val variant: GameVariant,
    private val randomizer: Randomizer = RandomSingleton.instance,
    private val shuffler: PossibleDigitsShuffler = RandomPossibleDigitsShuffler(randomizer.random()),
) {
    fun createRandomizedGridWithCages(checkCanceled: () -> Unit = {}): Grid {
        val grid = Grid(variant)

        logger.debug { "Randomizing grid..." }
        val witness = GridRandomizer(shuffler, variant).createGridValues(checkCanceled)
        logger.debug { "Creating cages..." }
        GridCageCreator(randomizer, grid, witness).createCages(checkCanceled)

        return grid
    }
}
