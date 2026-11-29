package org.piepmeyer.gauguin.difficulty.human.proof

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.piepmeyer.gauguin.calculation.GeneratedPuzzleAcceptance
import org.piepmeyer.gauguin.calculation.GeneratedPuzzleDecision
import org.piepmeyer.gauguin.calculation.GenerationConfigurationIssue
import org.piepmeyer.gauguin.creation.GenerationStageTimings
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.difficulty.GameDifficultyRatingService
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.PuzzleVerification
import org.piepmeyer.gauguin.math.PuzzleVerifier
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import org.piepmeyer.gauguin.options.DigitSetting
import org.piepmeyer.gauguin.options.NumeralSystem
import org.piepmeyer.gauguin.options.SingleCageUsage
import kotlin.time.measureTimedValue

private val logger = KotlinLogging.logger {}

/** Classification, exact uniqueness, and full proof replay on the completed public rules. */
class VerifiedGenerationAcceptance(
    private val ratings: GameDifficultyRatingService,
) : GeneratedPuzzleAcceptance {
    private val solver = PositiveDeductionSolver()

    override fun configurationIssue(request: GridGenerationRequest): GenerationConfigurationIssue? {
        val variant = request.variant
        val options = variant.options
        return when {
            variant.width !in 3..11 || variant.height !in 3..11 -> GenerationConfigurationIssue.BoardSize
            options.numeralSystem != NumeralSystem.Decimal || options.digitSetting != DigitSetting.FIRST_DIGIT_ONE ->
                GenerationConfigurationIssue.NumberDomain
            options.difficultiesSetting.size != 1 -> GenerationConfigurationIssue.DifficultySelection
            variant.width == 11 && variant.height == 11 && options.singleCageUsage == SingleCageUsage.NO_SINGLE_CAGES ->
                GenerationConfigurationIssue.SingletonConflict
            !ratings.isSupported(variant) -> GenerationConfigurationIssue.Uncalibrated
            else -> null
        }
    }

    override suspend fun evaluate(request: GridGenerationRequest, grid: Grid): GeneratedPuzzleDecision =
        evaluateMeasured(request, grid, null)

    override suspend fun evaluateMeasured(
        request: GridGenerationRequest,
        grid: Grid,
        timings: GenerationStageTimings?,
    ): GeneratedPuzzleDecision {
        if (configurationIssue(request) != null || grid.variant != request.variant) {
            return GeneratedPuzzleDecision.PublicConstraintsUnavailable
        }
        if (grid.cages.any { it.result !in 0..PublicPuzzle.MAX_GENERATED_TARGET }) {
            return GeneratedPuzzleDecision.InvalidArithmetic
        }
        if (grid.variant.width == 11 && grid.variant.height == 11 && grid.cages.count { it.cells.size == 1 } !in 3..7) {
            return GeneratedPuzzleDecision.SingletonCountOutsideProfile
        }
        val puzzle = PublicPuzzle.fromGrid(grid) ?: return GeneratedPuzzleDecision.PublicConstraintsUnavailable
        val (rated, ratingTime) = measureTimedValue { ratings.difficultyOfGrid(grid) }
        timings?.apply {
            rating = ratingTime
            assignedTier = rated
            difficultyScore = grid.difficulty.classicalRating
        }
        if (rated !in request.variant.options.difficultiesSetting) return GeneratedPuzzleDecision.DifficultyMismatch

        val (verification, exactTime) = measureTimedValue { PuzzleVerifier().verify(puzzle) }
        timings?.uniqueness = exactTime
        currentCoroutineContext().ensureActive()
        when (verification) {
            PuzzleVerification.Unique -> Unit
            PuzzleVerification.Nonunique -> return GeneratedPuzzleDecision.Nonunique
            PuzzleVerification.Unsatisfiable -> return GeneratedPuzzleDecision.Unsatisfiable
            else -> return GeneratedPuzzleDecision.UniquenessUnverified
        }

        val (result, proofTime) = measureTimedValue { solver.solveMeasured(puzzle, timings = timings) }
        timings?.apply {
            proof = proofTime - replay
            initialCandidateDensity = result.metrics?.initialProjectedCandidates?.toDouble()?.div(puzzle.size * puzzle.digits.size)
        }
        currentCoroutineContext().ensureActive()
        logger.debug { "Generation proof size=${puzzle.width}x${puzzle.height}, status=${result.status}, elapsed=$proofTime" }
        return if (result.status == DeductionStatus.Deduced) {
            GeneratedPuzzleDecision.Accepted
        } else {
            GeneratedPuzzleDecision.ProofUnavailable
        }
    }
}
