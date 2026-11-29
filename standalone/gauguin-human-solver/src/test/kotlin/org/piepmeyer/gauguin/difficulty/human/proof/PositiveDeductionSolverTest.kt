package org.piepmeyer.gauguin.difficulty.human.proof

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import org.piepmeyer.gauguin.creation.RandomCageGridCalculator
import org.piepmeyer.gauguin.creation.SeedRandomizerMock
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.proof.DeductionLimits
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import org.piepmeyer.gauguin.math.proof.PositiveProofVerifier
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant
import kotlin.time.measureTimedValue

class PositiveDeductionSolverTest : FunSpec({
    test("a complete independently replayed proof is deterministic and uses public clues only") {
        val grid = simplePuzzle(4)
        val puzzle = checkNotNull(PublicPuzzle.fromGrid(grid))
        val first = PositiveDeductionSolver().solve(puzzle)
        first.status shouldBe DeductionStatus.Deduced
        val proof = checkNotNull(first.proof)
        val metrics = checkNotNull(first.metrics)
        metrics.placementsExcludingGivens shouldBe 4
        metrics.eliminatedCandidates shouldBe 48
        grid.cells.forEach {
            it.userValue = 4
            it.possibles = setOf(4)
        }
        val other = PositiveDeductionSolver().solve(checkNotNull(PublicPuzzle.fromGrid(grid)))
        other.status shouldBe DeductionStatus.Deduced
        other.proof shouldBe proof
        grid.cells.count { it.userValue == 4 && it.possibles == setOf(4) } shouldBe 16
        val verifier = PositiveProofVerifier()
        verifier.replay(puzzle, proof).status shouldBe DeductionStatus.Deduced
        verifier.replay(puzzle, proof.copy(witnesses = proof.witnesses.dropLast(1))).status shouldBe DeductionStatus.VerifiedPrefix
    }

    test("stall contradiction cancellation and bounded unknown remain distinct across requests") {
        val solver = PositiveDeductionSolver()
        val free = checkNotNull(PublicPuzzle.fromGrid(simplePuzzle(3, wildcard = true)))
        val contradiction = simplePuzzle(3, wildcard = true).also {
            it.clearAllCages()
            addCage(it, listOf(0), GridCageAction.ACTION_NONE, 1)
            addCage(it, listOf(1), GridCageAction.ACTION_NONE, 1)
            for (cell in 2 until it.cells.size) addCage(it, listOf(cell), GridCageAction.ACTION_SINGLE_ALL_POSSIBLES, 0)
        }
        val public = checkNotNull(PublicPuzzle.fromGrid(contradiction))
        solver.solve(public).status shouldBe DeductionStatus.Contradictory
        var checks = 0
        solver.solve(free, canceled = { ++checks >= 25 }).status shouldBe DeductionStatus.Canceled
        solver.solve(free, limits = DeductionLimits(maxWork = 4)).status shouldBe DeductionStatus.Inconclusive
        solver.solve(free, limits = DeductionLimits(maxAssignments = 2)).status shouldBe DeductionStatus.Inconclusive
        solver.solve(checkNotNull(PublicPuzzle.fromGrid(simplePuzzle(3))), limits = DeductionLimits(maxSteps = 0)).status shouldBe
            DeductionStatus.Inconclusive
        coroutineScope {
            val stalled = async(Dispatchers.Default) { solver.solve(free) }
            val deduced = async(Dispatchers.Default) { solver.solve(checkNotNull(PublicPuzzle.fromGrid(simplePuzzle(3)))) }
            stalled.await().status shouldBe DeductionStatus.Stalled
            deduced.await().status shouldBe DeductionStatus.Deduced
        }
    }

    test("11x11 mixed cages produce a complete verified proof") {
        val puzzle = checkNotNull(PublicPuzzle.fromGrid(simplePuzzle(11)))
        val result = PositiveDeductionSolver().solve(puzzle)
        result.status shouldBe DeductionStatus.Deduced
        val proof = checkNotNull(result.proof)
        proof.witnesses.count { it.placement != null } shouldBe 121
        checkNotNull(result.metrics).placementsExcludingGivens shouldBe 24
        report("11x11-mixed-fixture", result)
    }

    test("11x11 classic seed 1 produces a valid replayable prefix or a complete certificate") {
        val variant = GameVariant(GridSize(11, 11), GameOptionsVariant.createClassic())
        val grid = withTimeout(15_000) {
            RandomCageGridCalculator(variant, SeedRandomizerMock(1)).calculate()
        }
        val puzzle = checkNotNull(PublicPuzzle.fromGrid(grid))
        val result = PositiveDeductionSolver().solve(puzzle)
        (result.status in setOf(DeductionStatus.Deduced, DeductionStatus.Stalled)) shouldBe true
        val proof = checkNotNull(result.proof)
        val (replay, elapsed) = measureTimedValue { PositiveProofVerifier().replay(puzzle, proof) }
        val expected = if (result.status == DeductionStatus.Deduced) DeductionStatus.Deduced else DeductionStatus.VerifiedPrefix
        replay.status shouldBe expected
        replay.verifiedSteps shouldBe proof.witnesses.size
        report("11x11-classic-seed-1", result, elapsed.inWholeMilliseconds)
    }
})

private fun simplePuzzle(size: Int, wildcard: Boolean = false): Grid {
    val grid = Grid(GameVariant(GridSize(size, size), GameOptionsVariant.createClassic()))
    fun digit(cell: Int) = (cell / size + cell % size) % size + 1
    for (row in 0 until size) {
        var column = 0
        while (column < size) {
            val index = row * size + column
            if (!wildcard && row % 2 == 0 && column % 4 == 2 && column + 1 < size) {
                addCage(grid, listOf(index, index + 1), GridCageAction.ACTION_ADD, digit(index) + digit(index + 1))
                column += 2
            } else {
                addCage(
                    grid, listOf(index),
                    if (wildcard) GridCageAction.ACTION_SINGLE_ALL_POSSIBLES else GridCageAction.ACTION_NONE,
                    digit(index),
                )
                column++
            }
        }
    }
    return grid
}

private fun addCage(grid: Grid, cells: List<Int>, action: GridCageAction, target: Int) {
    val type = if (cells.size == 1) GridCageType.SINGLE else GridCageType.DOUBLE_HORIZONTAL
    val cage = GridCage(grid.cages.size, true, action, type)
    cage.result = target
    cells.forEach { cage.addCell(grid.getCell(it)) }
    grid.addCage(cage)
}

private fun report(label: String, result: org.piepmeyer.gauguin.math.proof.DeductionResult, replayMs: Long? = null) {
    val m = checkNotNull(result.metrics)
    println(
        "PHASE2 label=$label status=${result.status} steps=${result.proof?.witnesses?.size} " +
            "initial=${m.initialCandidates} positional=${m.initialPositionalAssignments} unordered=${m.initialUnorderedAssignments} " +
            "reduced=${m.eliminatedCandidates} placements=${m.placementsExcludingGivens} drought=${m.longestPlacementDrought} " +
            "depth=${m.inferenceDepth} work=${m.workCheckpoints} elapsedMs=${m.elapsedMillis} replayMs=$replayMs " +
            "rules=${m.stepsByRule.toSortedMap()}",
    )
}
