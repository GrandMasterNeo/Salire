package org.piepmeyer.gauguin.difficulty.human.proof

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.piepmeyer.gauguin.creation.RandomCageGridCalculator
import org.piepmeyer.gauguin.creation.SeedRandomizerMock
import org.piepmeyer.gauguin.difficulty.GameDifficultyRater
import org.piepmeyer.gauguin.difficulty.GameDifficultyRatingService
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.proof.DeductionLimits
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import org.piepmeyer.gauguin.options.DifficultySetting
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.measureTimedValue

class Phase21TraversalSampleTest : FunSpec({
    test("classic 11x11 seed 1 across five tiers records paired bounded traversal outcomes").config(timeout = 4.minutes) {
        startKoin { modules(module { single { GameDifficultyRatingService() } }) }
        try {
            val rater = GameDifficultyRater()
            val solver = PositiveDeductionSolver()
            var returned = 0
            for (tier in DifficultySetting.entries) {
                val variant = GameVariant(GridSize(11, 11), GameOptionsVariant.createClassic().copy(difficultiesSetting = setOf(tier)))
                val (grid, generationTime) = measureTimedValue {
                    withTimeoutOrNull(15_000) { RandomCageGridCalculator(variant, SeedRandomizerMock(1)).calculate() }
                }
                if (grid == null) {
                    println("PHASE21 tier=${tier.name} seed=1 generation=TimedOut generationMs=${generationTime.inWholeMilliseconds}")
                    continue
                }
                returned++
                rater.difficulty(grid) shouldBe tier
                val puzzle = checkNotNull(PublicPuzzle.fromGrid(grid))
                for (traversal in DeductionTraversal.entries) {
                    val (result, time) = measureTimedValue {
                        solver.solve(puzzle, DeductionLimits(timeoutMillis = 6_000), traversal)
                    }
                    (result.status in setOf(DeductionStatus.Deduced, DeductionStatus.Stalled, DeductionStatus.Inconclusive)) shouldBe true
                    val metrics = result.metrics
                    println(
                        "PHASE21 tier=${tier.name} seed=1 generation=Returned generationMs=${generationTime.inWholeMilliseconds}" +
                            " traversal=$traversal status=${result.status} totalMs=${time.inWholeMilliseconds}" +
                            " initial=${metrics?.initialProjectedCandidates} reduced=${metrics?.eliminatedCandidates}" +
                            " steps=${result.proof?.witnesses?.size} placed=${metrics?.placementsExcludingGivens}" +
                            " depth=${metrics?.inferenceDepth} leverage=${metrics?.maximumDownstreamPlacements}" +
                            " drought=${metrics?.longestPlacementDrought} crossRule=${metrics?.crossRuleDependencies}" +
                            " work=${metrics?.workCheckpoints} rules=${metrics?.stepsByRule?.toSortedMap()}",
                    )
                }
            }
            (returned > 0) shouldBe true
        } finally {
            stopKoin()
        }
    }
})
