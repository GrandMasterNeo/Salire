package org.piepmeyer.gauguin.creation

import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.RandomSingleton
import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.options.GameVariant

data class GridGenerationRequest(
    val variant: GameVariant,
    val useMergingAlgorithm: Boolean = false,
)

class GridCalculatorFactory : KoinComponent {
    private val mergingCageGridCalculatorFactory: MergingCageGridCalculatorFactory by inject()

    fun createCalculator(request: GridGenerationRequest): GridCalculator =
        createCalculator(request.variant, useMergingAlgorithm = request.useMergingAlgorithm)

    fun createCalculator(
        variant: GameVariant,
        randomizer: Randomizer = RandomSingleton.instance,
        shuffler: PossibleDigitsShuffler = RandomPossibleDigitsShuffler(),
        useMergingAlgorithm: Boolean = false,
    ): GridCalculator =
        if (variant.gridSize.isSquare && !useMergingAlgorithm) {
            RandomCageGridCalculator(variant, randomizer, shuffler)
        } else {
            mergingCageGridCalculatorFactory.create(variant, randomizer, shuffler)
        }
}
