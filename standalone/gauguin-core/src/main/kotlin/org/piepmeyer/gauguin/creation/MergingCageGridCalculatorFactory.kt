package org.piepmeyer.gauguin.creation

import org.piepmeyer.gauguin.RandomSingleton
import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.creation.cage.CageRepertoire
import org.piepmeyer.gauguin.options.GameVariant

interface MergingCageGridCalculatorFactory {
    fun create(
        variant: GameVariant,
        randomizer: Randomizer = RandomSingleton.instance,
        shuffler: PossibleDigitsShuffler = RandomPossibleDigitsShuffler(),
        repertoire: CageRepertoire = CageRepertoire.Existing,
        arithmeticRandomizer: Randomizer? = null,
    ): GridCalculator
}
