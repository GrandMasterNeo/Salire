package org.piepmeyer.gauguin.difficulty.human.proof

import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.proof.DeductionInterrupted
import org.piepmeyer.gauguin.math.proof.DeductionLimits
import org.piepmeyer.gauguin.math.proof.DeductionPremise
import org.piepmeyer.gauguin.math.proof.DeductionResult
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import org.piepmeyer.gauguin.math.proof.LineAxis
import org.piepmeyer.gauguin.math.proof.PositiveProofVerifier
import org.piepmeyer.gauguin.math.proof.ProofBudget
import org.piepmeyer.gauguin.math.proof.ProofLine
import org.piepmeyer.gauguin.math.proof.ProofSession

/** Deterministic premise search. Only the proof kernel can commit a deduction. */
class PositiveDeductionSolver {
    suspend fun solve(
        puzzle: PublicPuzzle,
        limits: DeductionLimits = DeductionLimits(),
        canceled: () -> Boolean = { false },
    ): DeductionResult {
        val budget = ProofBudget.start(limits, canceled)
        var session: ProofSession? = null
        return try {
            budget.check()
            val state = ProofSession(puzzle, budget)
            session = state
            val search = PremiseSearch(state, budget)
            while (!state.isDeduced()) {
                if (!search.advance()) {
                    return DeductionResult(
                        DeductionStatus.Stalled, state.proof(), state.metrics(),
                        "No supported inference in the enabled rule families",
                    )
                }
            }
            val proof = state.proof()
            val metrics = state.metrics()
            val replay = PositiveProofVerifier().replay(puzzle, proof, limits, canceled)
            DeductionResult(replay.status, proof, metrics, replay.detail)
        } catch (interrupted: DeductionInterrupted) {
            DeductionResult(interrupted.status, session?.proof(), session?.metrics(), interrupted.message)
        }
    }
}

private class PremiseSearch(private val state: ProofSession, private val budget: ProofBudget) {
    private val puzzle = state.puzzle
    private val lines = LineAxis.entries.flatMap { axis ->
        val count = if (axis == LineAxis.Row) puzzle.height else puzzle.width
        (0 until count).map { ProofLine(axis, it) }
    }
    private val cageByCell = IntArray(puzzle.size).also { owners ->
        puzzle.cages.forEachIndexed { index, cage -> cage.cells.forEach { owners[it] = index } }
    }
    private val linesByCage = puzzle.cages.map { cage ->
        lines.filter { line -> state.cellsIn(line).any { it in cage.cells } }
    }

    fun advance(): Boolean {
        for (cell in 0 until puzzle.size) {
            budget.check()
            if (!state.hasPlacement(cell) && state.domain(cell).size == 1 &&
                state.advance(DeductionPremise.Singleton(cell))
            ) return true
        }
        for (line in lines) {
            for (cell in state.cellsIn(line)) {
                budget.check()
                if (state.domain(cell).size == 1 && state.advance(DeductionPremise.FixedPeer(line, cell))) return true
            }
        }
        for (cage in puzzle.cages.indices) {
            if (state.advance(DeductionPremise.CageSupport(cage))) return true
        }
        if (advanceLineRules()) return true
        if (advanceSubsets()) return true
        if (advanceCages()) return true
        return advanceFish()
    }

    private fun advanceLineRules(): Boolean {
        for (line in lines) {
            val cells = state.cellsIn(line)
            if (cells.size != puzzle.digits.size) continue
            for (digit in puzzle.digits) {
                budget.check()
                val positions = cells.filter { digit in state.domain(it) }
                if (positions.size == 1 && state.advance(DeductionPremise.LineSingle(line, digit))) return true
                val firstCage = positions.firstOrNull()?.let { cageByCell[it] } ?: continue
                if (positions.all { cageByCell[it] == firstCage } &&
                    state.advance(DeductionPremise.LineForcesCageDigit(line, firstCage, digit))
                ) return true
            }
        }
        return false
    }

    private fun advanceSubsets(): Boolean {
        for (line in lines) {
            val cells = state.cellsIn(line)
            for (size in 2..4) {
                val small = cells.filter { state.domain(it).size in 2..size }
                for (members in combinations(small, size)) {
                    if (state.advance(DeductionPremise.NakedSubset(line, members))) return true
                }
                if (cells.size != puzzle.digits.size) continue
                val confined = puzzle.digits.filter { digit -> cells.count { digit in state.domain(it) } in 1..size }
                for (members in combinations(confined, size)) {
                    if (state.advance(DeductionPremise.HiddenSubset(line, members.toSet()))) return true
                }
            }
        }
        return false
    }

    private fun advanceCages(): Boolean {
        for ((cage, cageLines) in linesByCage.withIndex()) {
            for (line in cageLines) {
                for (digit in puzzle.digits) {
                    if (state.advance(DeductionPremise.CageForcesLineDigit(cage, line, digit))) return true
                }
            }
        }
        for (target in puzzle.cages.indices) {
            if (puzzle.cages[target].cells.all { state.domain(it).size == 1 }) continue
            for (supporter in puzzle.cages.indices) {
                if (target == supporter) continue
                if (state.advance(DeductionPremise.CrossCageSupport(target, supporter))) return true
            }
        }
        return false
    }

    private fun advanceFish(): Boolean {
        for (axis in LineAxis.entries) {
            val full = lines.filter { it.axis == axis && state.cellsIn(it).size == puzzle.digits.size }
            for (digit in puzzle.digits) {
                for (size in 2..3) {
                    val eligible = full.filter { line -> state.cellsIn(line).count { digit in state.domain(it) } in 2..size }
                    for (bases in combinations(eligible, size)) {
                        if (state.advance(DeductionPremise.Fish(axis, bases.map { it.index }, digit))) return true
                    }
                }
            }
        }
        return false
    }
}

private fun <T> combinations(items: List<T>, size: Int): Sequence<List<T>> = sequence {
    suspend fun SequenceScope<List<T>>.visit(start: Int, members: List<T>) {
        if (members.size == size) {
            yield(members)
            return
        }
        for (i in start..items.size - (size - members.size)) visit(i + 1, members + items[i])
    }
    visit(0, emptyList())
}
