package org.piepmeyer.gauguin.creation

import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.creation.cage.CagePlacement
import org.piepmeyer.gauguin.options.DifficultySetting
import kotlin.random.Random
import kotlin.time.Duration

/** Optional request-local diagnostics. Never attached to a board or persisted. */
class GenerationStageTimings {
    var numerical: Duration = Duration.ZERO
    var geometry: Duration = Duration.ZERO
    var layout: List<CagePlacement>? = null
    var arithmetic: Duration = Duration.ZERO
    var rating: Duration = Duration.ZERO
    var uniqueness: Duration = Duration.ZERO
    var proof: Duration = Duration.ZERO
    var replay: Duration = Duration.ZERO
    var assignedTier: DifficultySetting? = null
    var difficultyScore: Double? = null
    var initialCandidateDensity: Double? = null
}

class SeededGenerationRandomizer(seed: Long) : Randomizer {
    private val source = Random(seed)
    override fun random(): Random = source
    override fun discard() = Unit
    override fun nextInt(maximumNumber: Int): Int = source.nextInt(maximumNumber)
    override fun nextDouble(): Double = source.nextDouble()
}
