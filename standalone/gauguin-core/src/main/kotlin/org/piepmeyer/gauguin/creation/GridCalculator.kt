package org.piepmeyer.gauguin.creation

import org.piepmeyer.gauguin.grid.Grid

class GridGenerationBudgetExceeded(message: String) : IllegalStateException(message)

enum class ConstructionRejection { Placement, Arithmetic, RepeatedValue, SingletonCount }

class CandidateConstructionException(val reason: ConstructionRejection) : IllegalStateException(reason.name)

fun interface GridCalculator {
    suspend fun calculate(): Grid

    suspend fun constructCandidate(timings: GenerationStageTimings? = null): Grid = calculate()
}
