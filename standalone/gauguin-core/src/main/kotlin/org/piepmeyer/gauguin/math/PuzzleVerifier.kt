package org.piepmeyer.gauguin.math

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.piepmeyer.gauguin.creation.dlx.DLX
import org.piepmeyer.gauguin.grid.GridCageAction.ACTION_MULTIPLY
import org.piepmeyer.gauguin.grid.GridCageAction.ACTION_NONE

/** Request-local positional enumeration, independent of the legacy candidate creators. */
internal fun PublicPuzzle.assignments(
    cage: PublicPuzzle.Cage,
    checkpoint: () -> Unit = {},
    onAssignment: () -> Unit = {},
): List<IntArray> {
    if (cage.operators == listOf(ACTION_NONE)) {
        return if (cage.target in digits) listOf(intArrayOf(cage.target)) else emptyList()
    }
    val positions = cage.cells
    val values = IntArray(positions.size)
    val output = mutableListOf<IntArray>()
    val positiveProduct = digits.first() > 0 && cage.operators == listOf(ACTION_MULTIPLY)

    fun visit(index: Int, remainingProduct: Int) {
        checkpoint()
        if (index == positions.size) {
            if (cage.matches(values)) {
                onAssignment()
                output += values.copyOf()
            }
            return
        }
        val position = positions[index]
        for (value in digits) {
            if (positiveProduct && (remainingProduct <= 0 || remainingProduct % value != 0)) continue
            if ((0 until index).any {
                    values[it] == value &&
                        (positions[it] / width == position / width || positions[it] % width == position % width)
                }
            ) continue
            values[index] = value
            visit(index + 1, if (positiveProduct) remainingProduct / value else remainingProduct)
        }
    }

    visit(0, cage.target)
    return output
}

sealed interface PuzzleVerification {
    data object Unsatisfiable : PuzzleVerification
    data object Unique : PuzzleVerification
    data object Nonunique : PuzzleVerification
    data object Canceled : PuzzleVerification
    data object TimedOut : PuzzleVerification
    data object WorkLimit : PuzzleVerification
    data object InvalidDefinition : PuzzleVerification
    data object InvalidSolution : PuzzleVerification
}

class PuzzleVerifier(
    private val timeoutMillis: Long = 5_000,
    private val maxWork: Int = 1_000_000,
    private val maxAssignmentRows: Int = 40_000,
    private val nanoTime: () -> Long = System::nanoTime,
) {
    init {
        require(timeoutMillis in 0..300_000 && maxWork >= 0 && maxAssignmentRows > 0)
    }

    private class BudgetExceeded(val result: PuzzleVerification) : RuntimeException(null, null, false, false)

    suspend fun verify(puzzle: PublicPuzzle?): PuzzleVerification = verify(puzzle) {}

    internal suspend fun revealValue(puzzle: PublicPuzzle, cellNumber: Int): Int? {
        var value: Int? = null
        val result = verify(puzzle) { value = it.getOrNull(cellNumber) }
        return if (result == PuzzleVerification.Unique) value else null
    }

    private suspend fun verify(
        puzzle: PublicPuzzle?,
        onUnique: (List<Int>) -> Unit,
    ): PuzzleVerification {
        if (puzzle == null) return PuzzleVerification.InvalidDefinition
        val context = currentCoroutineContext()
        val started = nanoTime()
        var work = 0
        fun checkpoint() {
            context.ensureActive()
            if ((nanoTime() - started) / 1_000_000 >= timeoutMillis) throw BudgetExceeded(PuzzleVerification.TimedOut)
            if (work++ >= maxWork) throw BudgetExceeded(PuzzleVerification.WorkLimit)
        }

        return try {
            checkpoint()
            solve(puzzle, ::checkpoint, onUnique)
        } catch (_: CancellationException) {
            PuzzleVerification.Canceled
        } catch (limit: BudgetExceeded) {
            limit.result
        }
    }

    private fun solve(
        puzzle: PublicPuzzle,
        checkpoint: () -> Unit,
        onUnique: (List<Int>) -> Unit,
    ): PuzzleVerification {
        val digits = puzzle.digits
        val width = puzzle.width
        val height = puzzle.height
        val cageCount = puzzle.cages.size
        // At least one full line direction must use every digit. Shorter lines only prohibit duplicates.
        val rowOffset = if (width >= height) cageCount else cageCount + width * digits.size
        val columnOffset = if (width >= height) cageCount + height * digits.size else cageCount
        val primaryColumns = cageCount + (if (width == height) width + height else minOf(width, height)) * digits.size
        val rows = mutableListOf<Pair<PublicPuzzle.Cage, IntArray>>()
        val cageByRow = mutableListOf<Int>()
        var nodes = 0
        var enumerated = 0
        for ((index, cage) in puzzle.cages.withIndex()) {
            val assignments = puzzle.assignments(cage, checkpoint) {
                if (++enumerated > maxAssignmentRows) throw BudgetExceeded(PuzzleVerification.WorkLimit)
            }
            if (assignments.isEmpty()) return PuzzleVerification.Unsatisfiable
            if (assignments.size > maxAssignmentRows - rows.size) throw BudgetExceeded(PuzzleVerification.WorkLimit)
            for (values in assignments) {
                rows += cage to values
                cageByRow += index
                nodes += 1 + 2 * values.size
            }
        }

        val answer = IntArray(puzzle.size)
        val dlx = DLX(cageCount + (width + height) * digits.size, nodes, DLX.SolveType.MULTIPLE, primaryColumns, checkpoint) { chosen ->
            for (i in chosen) {
                val (cage, values) = rows[i]
                cage.cells.forEachIndexed { index, position -> answer[position] = values[index] }
            }
        }
        for ((index, row) in rows.withIndex()) {
            checkpoint()
            val (cage, values) = row
            dlx.addNode(cageByRow[index], index)
            cage.cells.forEachIndexed { i, position ->
                val digit = digits.indexOf(values[i])
                dlx.addNode(rowOffset + (position / width) * digits.size + digit, index)
                dlx.addNode(columnOffset + (position % width) * digits.size + digit, index)
            }
        }
        return when (dlx.solve()) {
            0 -> PuzzleVerification.Unsatisfiable
            1 -> {
                val solution = answer.toList()
                if (!puzzle.isComplete(solution)) return PuzzleVerification.InvalidSolution
                checkpoint()
                onUnique(solution)
                PuzzleVerification.Unique
            }
            else -> PuzzleVerification.Nonunique
        }
    }
}
