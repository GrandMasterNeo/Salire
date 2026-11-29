package org.piepmeyer.gauguin.difficulty.human.proof

import org.piepmeyer.gauguin.creation.GenerationStageTimings
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.proof.DeductionInterrupted
import org.piepmeyer.gauguin.math.proof.DeductionLimits
import org.piepmeyer.gauguin.math.proof.DeductionPremise
import org.piepmeyer.gauguin.math.proof.DeductionResult
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import org.piepmeyer.gauguin.math.proof.DeductionWitness
import org.piepmeyer.gauguin.math.proof.LineAxis
import org.piepmeyer.gauguin.math.proof.PositiveProofVerifier
import org.piepmeyer.gauguin.math.proof.ProofBudget
import org.piepmeyer.gauguin.math.proof.ProofLine
import org.piepmeyer.gauguin.math.proof.ProofSession
import org.piepmeyer.gauguin.math.proof.TotalRelation

import kotlin.time.measureTimedValue

enum class DeductionTraversal { Forward, Reverse }

/** Deterministic premise search. Only the proof kernel can commit a deduction. */
class PositiveDeductionSolver {
    suspend fun solve(
        puzzle: PublicPuzzle,
        limits: DeductionLimits = DeductionLimits(),
        canceled: () -> Boolean = { false },
    ): DeductionResult = solve(puzzle, limits, DeductionTraversal.Forward, canceled)

    suspend fun solve(
        puzzle: PublicPuzzle,
        limits: DeductionLimits = DeductionLimits(),
        traversal: DeductionTraversal,
        canceled: () -> Boolean = { false },
    ): DeductionResult = solveMeasured(puzzle, limits, traversal, canceled)

    internal suspend fun solveMeasured(
        puzzle: PublicPuzzle,
        limits: DeductionLimits = DeductionLimits(),
        traversal: DeductionTraversal = DeductionTraversal.Forward,
        canceled: () -> Boolean = { false },
        timings: GenerationStageTimings? = null,
    ): DeductionResult {
        val budget = ProofBudget.start(limits, canceled)
        var session: ProofSession? = null
        return try {
            budget.check()
            val state = ProofSession(puzzle, budget)
            session = state
            val search = PremiseSearch(state, budget, traversal)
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
            val (replay, elapsed) = measureTimedValue { PositiveProofVerifier().replay(puzzle, proof, limits, canceled) }
            timings?.replay = elapsed
            DeductionResult(replay.status, proof, metrics, replay.detail)
        } catch (interrupted: DeductionInterrupted) {
            DeductionResult(interrupted.status, session?.proof(), session?.metrics(), interrupted.message)
        }
    }
}

internal class PremiseSearch(
    private val state: ProofSession,
    private val budget: ProofBudget,
    traversal: DeductionTraversal,
    private val accept: (DeductionWitness) -> Boolean = { true },
) {
    private val reverse = traversal == DeductionTraversal.Reverse
    private fun <T> ordered(items: List<T>): List<T> = if (reverse) items.asReversed() else items
    private val puzzle = state.puzzle
    private val lines = ordered(LineAxis.entries.flatMap { axis ->
        val count = if (axis == LineAxis.Row) puzzle.height else puzzle.width
        (0 until count).map { ProofLine(axis, it) }
    })
    private val cells = ordered((0 until puzzle.size).toList())
    private val cageOrder = ordered(puzzle.cages.indices.toList())
    private val digits = ordered(puzzle.digits)
    private val cageByCell = IntArray(puzzle.size).also { owners ->
        puzzle.cages.forEachIndexed { index, cage -> cage.cells.forEach { owners[it] = index } }
    }
    private val linesByCage = puzzle.cages.map { cage ->
        lines.filter { line -> state.cellsIn(line).any { it in cage.cells } }
    }

    private fun tryPremise(premise: DeductionPremise) = state.advance(premise, accept)

    fun advance(): Boolean {
        for (cell in cells) {
            budget.check()
            if (!state.hasPlacement(cell) && state.domain(cell).size == 1 &&
                tryPremise(DeductionPremise.Singleton(cell))
            ) return true
        }
        for (line in lines) {
            for (cell in ordered(state.cellsIn(line))) {
                budget.check()
                if (state.domain(cell).size == 1 && tryPremise(DeductionPremise.FixedPeer(line, cell))) return true
            }
        }
        for (cage in cageOrder) {
            if (tryPremise(DeductionPremise.CageSupport(cage))) return true
        }
        if (advanceLineRules()) return true
        if (advanceSubsets()) return true
        if (advanceCages()) return true
        if (advanceFish()) return true
        return advanceExpanded()
    }

    private fun advanceLineRules(): Boolean {
        for (line in lines) {
            val cells = state.cellsIn(line)
            if (cells.size != puzzle.digits.size) continue
            for (digit in digits) {
                budget.check()
                val positions = cells.filter { digit in state.domain(it) }
                if (positions.size == 1 && tryPremise(DeductionPremise.LineSingle(line, digit))) return true
                val firstCage = positions.firstOrNull()?.let { cageByCell[it] } ?: continue
                if (positions.all { cageByCell[it] == firstCage } &&
                    tryPremise(DeductionPremise.LineForcesCageDigit(line, firstCage, digit))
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
                    if (tryPremise(DeductionPremise.NakedSubset(line, members))) return true
                }
                if (cells.size != puzzle.digits.size) continue
                val confined = puzzle.digits.filter { digit -> cells.count { digit in state.domain(it) } in 1..size }
                for (members in combinations(confined, size)) {
                    if (tryPremise(DeductionPremise.HiddenSubset(line, members.toSet()))) return true
                }
            }
        }
        return false
    }

    private fun advanceCages(): Boolean {
        for (cage in cageOrder) {
            for (line in linesByCage[cage]) {
                for (digit in digits) {
                    if (tryPremise(DeductionPremise.CageForcesLineDigit(cage, line, digit))) return true
                }
            }
        }
        for (target in cageOrder) {
            if (puzzle.cages[target].cells.all { state.domain(it).size == 1 }) continue
            for (supporter in cageOrder) {
                if (target == supporter) continue
                if (tryPremise(DeductionPremise.CrossCageSupport(target, supporter))) return true
            }
        }
        return false
    }

    private fun advanceFish(): Boolean {
        for (axis in LineAxis.entries) {
            val full = lines.filter { it.axis == axis && state.cellsIn(it).size == puzzle.digits.size }
            for (digit in digits) {
                for (size in 2..3) {
                    val eligible = full.filter { line -> state.cellsIn(line).count { digit in state.domain(it) } in 2..size }
                    for (bases in combinations(eligible, size)) {
                        if (tryPremise(DeductionPremise.Fish(axis, bases.map { it.index }, digit))) return true
                    }
                }
            }
        }
        return false
    }

    private fun advanceExpanded(): Boolean {
        for (line in lines) {
            val lineCells = state.cellsIn(line)
            if (lineCells.any { state.domain(it).size < digits.size } &&
                tryPremise(DeductionPremise.AllDifferent(line))
            ) return true
        }

        val bivalue = cells.filter { state.domain(it).size == 2 }
        for (pivot in bivalue) {
            val wings = bivalue.filter { it != pivot && shareLine(it, pivot) }
            for (pair in combinations(wings, 2)) {
                if (tryPremise(DeductionPremise.Wing(pivot, pair))) return true
            }
        }

        for (cage in cageOrder) {
            val pairCells = puzzle.cages[cage].cells.filter { state.domain(it).size == 2 }
            for (pair in combinations(pairCells, 2)) {
                if (tryPremise(DeductionPremise.CageComplement(cage, pair))) return true
            }
            for (line in linesByCage[cage]) {
                for (cell in state.cellsIn(line)) {
                    if (state.domain(cell).size == 2 &&
                        tryPremise(DeductionPremise.CellCagePair(line, cell, cage))
                    ) return true
                }
            }
        }

        return advanceJoins() || advanceTotals()
    }

    private val neighbors by lazy(LazyThreadSafetyMode.NONE) {
        linesByCage.mapIndexed { root, cageLines ->
            cageOrder.filter { it != root && linesByCage[it].any { line -> line in cageLines } }
        }
    }

    private fun advanceJoins(): Boolean {
        // Connected scopes only. Bound premise discovery as well as the kernel's join size.
        var frontier = cageOrder.filter { cage -> puzzle.cages[cage].cells.any { state.domain(it).size > 1 } }
            .map { listOf(it) }
        for (size in 2..4) {
            val cap = if (size == 4) 96 else 192
            frontier = frontier.asSequence().flatMap { members ->
                members.asSequence().flatMap { neighbors[it].asSequence() }.filter { it !in members }
                    .map { (members + it).sorted() }
            }.distinct().take(cap).toList()
            if (size >= 3) {
                for (group in frontier) if (tryPremise(DeductionPremise.CageJoin(group))) return true
            }
        }
        return false
    }

    private fun advanceTotals(): Boolean {
        val windows = buildList {
            for (axis in LineAxis.entries) {
                val full = lines.filter { it.axis == axis && state.cellsIn(it).size == digits.size }
                for (size in 1..3) addAll(full.windowed(size))
                if (full.size > 3) add(full)
            }
        }
        var checked = 0
        for (window in windows) {
            for (cage in cageOrder) {
                if (window.none { it in linesByCage[cage] } || puzzle.cages[cage].cells.all { state.domain(it).size == 1 }) continue
                if (++checked > 192) return false
                if (tryPremise(DeductionPremise.LineTotal(window, cage, TotalRelation.Exact))) return true
            }
        }
        return false
    }

    private fun shareLine(a: Int, b: Int): Boolean =
        a / puzzle.width == b / puzzle.width || a % puzzle.width == b % puzzle.width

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
