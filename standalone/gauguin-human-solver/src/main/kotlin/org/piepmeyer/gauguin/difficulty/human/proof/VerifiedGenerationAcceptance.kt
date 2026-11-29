package org.piepmeyer.gauguin.difficulty.human.proof

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.piepmeyer.gauguin.calculation.GeneratedPuzzleAcceptance
import org.piepmeyer.gauguin.calculation.GeneratedPuzzleDecision
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.difficulty.GameDifficultyRatingService
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import kotlin.time.measureTimedValue

private val logger = KotlinLogging.logger {}

/** The calculators independently certify uniqueness before passing a candidate to this gate. */
class VerifiedGenerationAcceptance(
    private val ratings: GameDifficultyRatingService,
) : GeneratedPuzzleAcceptance {
    private val solver = PositiveDeductionSolver()

    override suspend fun evaluate(request: GridGenerationRequest, grid: Grid): GeneratedPuzzleDecision {
        val rated = ratings.difficultyOfGrid(grid)
        if (rated !in request.variant.options.difficultiesSetting) return GeneratedPuzzleDecision.DifficultyMismatch
        if (grid.variant.width == 11 && grid.variant.height == 11 && grid.cages.count { it.cells.size == 1 } !in 3..7) {
            return GeneratedPuzzleDecision.SingletonCountOutsideProfile
        }
        val puzzle = PublicPuzzle.fromGrid(grid) ?: return GeneratedPuzzleDecision.PublicConstraintsUnavailable
        val result = measureTimedValue { solver.solve(puzzle) }
        currentCoroutineContext().ensureActive()
        logger.debug { "Generation proof size=${puzzle.width}x${puzzle.height}, status=${result.value.status}, elapsed=${result.duration}" }
        // Deduced is returned only after a complete independent replay from public constraints.
        return if (result.value.status == DeductionStatus.Deduced) {
            GeneratedPuzzleDecision.Accepted
        } else {
            GeneratedPuzzleDecision.ProofUnavailable
        }
    }
}
