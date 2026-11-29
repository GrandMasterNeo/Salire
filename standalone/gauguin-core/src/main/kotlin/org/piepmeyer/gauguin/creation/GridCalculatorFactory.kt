package org.piepmeyer.gauguin.creation

import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.RandomSingleton
import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.creation.cage.CageRepertoire
import org.piepmeyer.gauguin.options.GameVariant
import kotlin.random.Random

data class GridGenerationRequest(
    val variant: GameVariant,
    val useMergingAlgorithm: Boolean = false,
    val seed: Long? = null,
    val repertoire: CageRepertoire = CageRepertoire.Existing,
)

class GridCalculatorFactory : KoinComponent {
    private val mergingCageGridCalculatorFactory: MergingCageGridCalculatorFactory by inject()

    fun createCalculator(request: GridGenerationRequest): GridCalculator {
        val source = Random(request.seed ?: Random.Default.nextLong())
        return createCalculator(
            request.variant,
            SeededGenerationRandomizer(source.nextLong()),
            RandomPossibleDigitsShuffler(Random(source.nextLong())),
            request.useMergingAlgorithm,
            request.repertoire,
            SeededGenerationRandomizer(source.nextLong()),
        )
    }

    fun createCalculator(
        variant: GameVariant,
        randomizer: Randomizer = RandomSingleton.instance,
        shuffler: PossibleDigitsShuffler = RandomPossibleDigitsShuffler(),
        useMergingAlgorithm: Boolean = false,
        repertoire: CageRepertoire = CageRepertoire.Existing,
        arithmeticRandomizer: Randomizer? = null,
    ): GridCalculator =
        if (variant.gridSize.isSquare && !useMergingAlgorithm) {
            RandomCageGridCalculator(variant, randomizer, shuffler, repertoire, arithmeticRandomizer)
        } else {
            mergingCageGridCalculatorFactory.create(variant, randomizer, shuffler, repertoire, arithmeticRandomizer)
        }
}
