package org.piepmeyer.gauguin.creation.dlx

import kotlinx.coroutines.CancellationException
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.PuzzleVerification
import org.piepmeyer.gauguin.math.PuzzleVerifier

/** Compatibility entry point for existing diagnostics. Unknown outcomes never count as solutions. */
class MathDokuDLX(private val grid: Grid) {
    suspend fun solve(type: DLX.SolveType): Int =
        when (val result = PuzzleVerifier().verify(PublicPuzzle.fromGrid(grid))) {
            PuzzleVerification.Unsatisfiable -> 0
            is PuzzleVerification.Unique -> 1
            PuzzleVerification.Nonunique -> if (type == DLX.SolveType.ONE) 1 else 2
            PuzzleVerification.Canceled -> throw CancellationException("Puzzle verification canceled")
            else -> error("Puzzle verification did not establish a solution count: $result")
        }
}
