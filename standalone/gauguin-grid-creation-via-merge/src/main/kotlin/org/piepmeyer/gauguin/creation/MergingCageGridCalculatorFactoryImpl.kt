package org.piepmeyer.gauguin.creation

import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.creation.cage.CageRepertoire
import org.piepmeyer.gauguin.options.GameVariant

class MergingCageGridCalculatorFactoryImpl : MergingCageGridCalculatorFactory {
    override fun create(
        variant: GameVariant,
        randomizer: Randomizer,
        shuffler: PossibleDigitsShuffler,
        repertoire: CageRepertoire,
        arithmeticRandomizer: Randomizer?,
    ): GridCalculator = MergingCageGridCalculator(variant, randomizer, shuffler, repertoire, arithmeticRandomizer)
}
