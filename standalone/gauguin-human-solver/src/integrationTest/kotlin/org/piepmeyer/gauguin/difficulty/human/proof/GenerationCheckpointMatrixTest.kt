package org.piepmeyer.gauguin.difficulty.human.proof

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.piepmeyer.gauguin.calculation.GeneratedPuzzleDecision
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.creation.MergingCageGridCalculator
import org.piepmeyer.gauguin.creation.RandomCageGridCalculator
import org.piepmeyer.gauguin.creation.RandomPossibleDigitsShuffler
import org.piepmeyer.gauguin.creation.SeedRandomizerMock
import org.piepmeyer.gauguin.difficulty.GameDifficultyRater
import org.piepmeyer.gauguin.difficulty.GameDifficultyRatingService
import org.piepmeyer.gauguin.game.save.SavedGameVariant
import org.piepmeyer.gauguin.game.save.SavedGrid
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.PuzzleVerification
import org.piepmeyer.gauguin.math.PuzzleVerifier
import org.piepmeyer.gauguin.math.proof.DeductionLimits
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import org.piepmeyer.gauguin.math.proof.PositiveProofVerifier
import org.piepmeyer.gauguin.options.DifficultySetting
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.measureTimedValue

/** A bounded measurement matrix. Timed-out trials stay visible in the denominator. */
class GenerationCheckpointMatrixTest : FunSpec({
    test("both configured generators across all square sizes and named tiers").config(timeout = 10.minutes) {
        startKoin { modules(module { single { GameDifficultyRatingService() } }) }
        try {
            val rater = GameDifficultyRater()
            val solver = PositiveDeductionSolver()
            val trialMs = System.getProperty("salire.matrix.budget")?.toLongOrNull() ?: 2000L
            val seed = 1
            var trials = 0
            for (size in 6..11) {
                // Large boards run before the smaller control cases.
                trials += measureSize(size, seed, trialMs, rater, solver)
            }
            for (size in 3..5) trials += measureSize(size, seed, trialMs, rater, solver)
            trials shouldBe 90
        } finally {
            stopKoin()
        }
    }

    test("new seeds probe the tier gaps on 6×6 and 11×11 without changing acceptance").config(timeout = 5.minutes) {
        startKoin { modules(module { single { GameDifficultyRatingService() } }) }
        try {
            val rater = GameDifficultyRater()
            val solver = PositiveDeductionSolver()
            var trials = 0
            for (size in listOf(6, 11)) for (seed in listOf(0, 2)) {
                trials += measureSize(
                    size, seed, 2_000, rater, solver,
                    algorithms = listOf(true), label = "TIER_PROBE",
                )
                trials += measureSize(
                    size, seed, 3_000, rater, solver,
                    algorithms = listOf(false),
                    tiers = listOf(DifficultySetting.UNIFICATION, DifficultySetting.MASTERY),
                    label = "TIER_PROBE",
                )
            }
            trials shouldBe 28
        } finally {
            stopKoin()
        }
    }

    test("the app acceptance policy accepts a certified classic 11×11 and rejects a merge difficulty mismatch") {
        val ratings = GameDifficultyRatingService()
        val acceptance = VerifiedGenerationAcceptance(ratings)
        startKoin { modules(module { single { ratings } }) }
        try {
            val classic = request(11, DifficultySetting.DISCOVERY, merging = false)
            val classicRandom = SeedRandomizerMock(1)
            val classicGrid = RandomCageGridCalculator(
                classic.variant, classicRandom, RandomPossibleDigitsShuffler(classicRandom.random()),
            ).calculate()
            acceptance.evaluate(classic, classicGrid) shouldBe GeneratedPuzzleDecision.Accepted

            val merging = request(6, DifficultySetting.REFINEMENT, merging = true)
            val mergingRandom = SeedRandomizerMock(1)
            val mergingGrid = MergingCageGridCalculator(
                merging.variant, mergingRandom, RandomPossibleDigitsShuffler(mergingRandom.random()),
            ).calculate()
            val ratedTier = checkNotNull(ratings.difficultyOfGrid(mergingGrid))
            val otherTier = DifficultySetting.entries.first { it != ratedTier }
            val mismatchedRequest = request(6, otherTier, merging = true)
            val mismatchedGrid = SavedGrid.fromGrid(mergingGrid)
                .copy(variant = SavedGameVariant.fromVariant(mismatchedRequest.variant)).toGrid()
            ratings.difficultyOfGrid(mismatchedGrid) shouldBe ratedTier
            PuzzleVerifier().verify(PublicPuzzle.fromGrid(mismatchedGrid)) shouldBe PuzzleVerification.Unique
            acceptance.evaluate(mismatchedRequest, mismatchedGrid) shouldBe GeneratedPuzzleDecision.DifficultyMismatch
        } finally {
            stopKoin()
        }
    }
})

private fun request(size: Int, tier: DifficultySetting, merging: Boolean): GridGenerationRequest =
    GridGenerationRequest(
        GameVariant(GridSize(size, size), GameOptionsVariant.createClassic().copy(difficultiesSetting = setOf(tier))),
        useMergingAlgorithm = merging,
    )

private suspend fun measureSize(
    size: Int,
    seed: Int,
    trialMs: Long,
    rater: GameDifficultyRater,
    solver: PositiveDeductionSolver,
    algorithms: List<Boolean> = listOf(false, true),
    tiers: List<DifficultySetting> = DifficultySetting.entries,
    label: String = "MATRIX",
): Int {
    for (merging in algorithms) for (tier in tiers) {
        val variant = request(size, tier, merging).variant
        val randomizer = SeedRandomizerMock(seed)
        val shuffler = RandomPossibleDigitsShuffler(randomizer.random())
        val calculator = if (merging) MergingCageGridCalculator(variant, randomizer, shuffler)
            else RandomCageGridCalculator(variant, randomizer, shuffler)
        val header = "$label size=$size merging=$merging tier=$tier seed=$seed budgetMs=$trialMs"
        println("$header start=true")
        val generated = measureTimedValue { runCatching { withTimeoutOrNull(trialMs) { calculator.calculate() } } }
        val problem = generated.value.exceptionOrNull()
        if (problem is CancellationException) throw problem
        val grid = generated.value.getOrNull()
        if (grid == null) {
            println("$header generation=${generated.value.exceptionOrNull()?.javaClass?.simpleName ?: "TimedOutCanceled"} genMs=${generated.duration.inWholeMilliseconds}")
            continue
        }
        val rated = rater.difficulty(grid)
        val puzzle = checkNotNull(PublicPuzzle.fromGrid(grid))
        val unique = measureTimedValue { PuzzleVerifier().verify(puzzle) }
        val limits = DeductionLimits(timeoutMillis = 1200)
        val proof = measureTimedValue { solver.solve(puzzle, limits) }
        val replay = measureTimedValue {
            if (proof.value.status == DeductionStatus.Deduced) {
                PositiveProofVerifier().replay(puzzle, checkNotNull(proof.value.proof), limits).status
            } else null
        }
        val singletons = grid.cages.count { it.cells.size == 1 }
        val score = grid.difficulty.classicalRating
        println(
            "$header generation=Returned genMs=${generated.duration.inWholeMilliseconds} rated=$rated score=$score singletons=$singletons " +
                "unique=${unique.value} uniqueMs=${unique.duration.inWholeMilliseconds} " +
                "proof=${proof.value.status} proofMs=${proof.duration.inWholeMilliseconds} " +
                "replay=${replay.value} replayMs=${replay.duration.inWholeMilliseconds}",
        )
        unique.value shouldBe PuzzleVerification.Unique
    }
    return algorithms.size * tiers.size
}
