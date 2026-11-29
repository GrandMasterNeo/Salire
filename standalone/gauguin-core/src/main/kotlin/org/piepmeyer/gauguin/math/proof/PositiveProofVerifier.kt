package org.piepmeyer.gauguin.math.proof

import org.piepmeyer.gauguin.grid.GridCageAction.ACTION_NONE
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.assignments
import java.security.MessageDigest
import java.util.BitSet
import java.util.Collections

private const val PROOF_VERSION = 1
private const val MAX_PAIR_PRODUCT = 10_000L

/** Reconstructs every premise from the public puzzle and the already verified prefix. */
class PositiveProofVerifier {
    /** Recheck exactly one implication under the same explicit player assumptions. */
    suspend fun verifyPlayerStep(
        puzzle: PublicPuzzle,
        entries: List<Int?>,
        witness: DeductionWitness,
        limits: DeductionLimits = DeductionLimits(),
        canceled: () -> Boolean = { false },
    ): ProofReplayResult {
        val budget = ProofBudget.start(limits, canceled)
        return try {
            budget.check()
            val state = ProofSession.forPlayer(puzzle, budget, entries)
            state.checkConsistency()
            if (!state.replay(witness)) {
                return ProofReplayResult(DeductionStatus.InvalidProof, 0, "Player-step witness differs from its derived consequence")
            }
            state.checkConsistency()
            ProofReplayResult(DeductionStatus.VerifiedPrefix, 1)
        } catch (interrupted: DeductionInterrupted) {
            ProofReplayResult(interrupted.status, 0, interrupted.message, interrupted.limitReached)
        }
    }

    suspend fun replay(
        puzzle: PublicPuzzle,
        proof: DeductionProof,
        limits: DeductionLimits = DeductionLimits(),
        canceled: () -> Boolean = { false },
    ): ProofReplayResult {
        var verified = 0
        val budget = ProofBudget.start(limits, canceled)
        return try {
            budget.check()
            if (proof.version != PROOF_VERSION || proof.puzzleSha256 != puzzle.proofIdentity()) {
                return ProofReplayResult(DeductionStatus.InvalidProof, 0, "Proof version or puzzle digest differs")
            }
            val state = ProofSession(puzzle, budget)
            for (witness in proof.witnesses) {
                state.checkConsistency()
                if (!state.replay(witness)) {
                    return ProofReplayResult(DeductionStatus.InvalidProof, verified, "Witness differs from its derived consequence")
                }
                verified++
            }
            val status = if (state.isDeduced()) DeductionStatus.Deduced else DeductionStatus.VerifiedPrefix
            ProofReplayResult(status, verified)
        } catch (interrupted: DeductionInterrupted) {
            ProofReplayResult(interrupted.status, verified, interrupted.message, interrupted.limitReached)
        }
    }
}

/** Private request state with a public premise interface for strategy proposers. */
class ProofSession private constructor(
    val puzzle: PublicPuzzle,
    private val budget: ProofBudget,
    entries: List<Int?>,
) {
    constructor(puzzle: PublicPuzzle, budget: ProofBudget) : this(puzzle, budget, emptyList())

    companion object {
        /** Conditional analysis only. Global proof replay always starts without entries. */
        fun forPlayer(puzzle: PublicPuzzle, budget: ProofBudget, entries: List<Int?>): ProofSession {
            if (entries.size != puzzle.size || entries.any { it != null && it !in puzzle.digits }) {
                throw DeductionInterrupted(DeductionStatus.Contradictory, "Player entries do not fit the public domain")
            }
            return ProofSession(puzzle, budget, entries)
        }
    }

    private data class TupleView(val domains: List<Set<Int>>, val rows: List<IntArray>) {
        val evidence by lazy(LazyThreadSafetyMode.NONE) {
            val canonical = rows.joinToString(";") { it.joinToString(",") }
            CageAssignmentEvidence(rows.size, canonical.sha256())
        }
    }

    private val digits = Collections.unmodifiableSet(puzzle.digits.toSet())
    private val domains = Array(puzzle.size) { digits }
    private val placements = arrayOfNulls<Int>(puzzle.size)
    private val lastChange = IntArray(puzzle.size) { -1 }
    private val witnesses = mutableListOf<DeductionWitness>()
    private val depths = mutableListOf<Int>()
    private val lines = LineAxis.entries.flatMap { axis ->
        val count = if (axis == LineAxis.Row) puzzle.height else puzzle.width
        (0 until count).map { ProofLine(axis, it) }
    }.associateWith { line ->
        val indices = if (line.axis == LineAxis.Row) {
            (0 until puzzle.width).map { column -> line.index * puzzle.width + column }
        } else {
            (0 until puzzle.height).map { row -> row * puzzle.width + line.index }
        }
        Collections.unmodifiableList(indices)
    }
    private val cachedTuples = arrayOfNulls<TupleView>(puzzle.cages.size)
    private val initialTuples: List<List<IntArray>>
    private val initialPositionalAssignments: Int
    private val initialUnorderedAssignments: Int
    private val initialProjectedCandidates: Int
    private val fingerprint = puzzle.proofIdentity()

    init {
        val n = maxOf(puzzle.width, puzzle.height)
        val expected = when (budget.limits.profile) {
            DeductionProfile.PositiveDecimal -> 1..n
            DeductionProfile.LegacyZeroOrigin -> 0 until n
        }
        if (n > 11 || puzzle.digits != expected.toList()) {
            throw DeductionInterrupted(DeductionStatus.Inconclusive, "Puzzle digits are outside the selected proof profile")
        }
        entries.forEachIndexed { cell, entry ->
            if (entry != null) {
                domains[cell] = setOf(entry)
                placements[cell] = entry
            }
        }
        var tuples = 0
        initialTuples = puzzle.cages.map { cage ->
            val rows = puzzle.assignments(cage, budget::check) {
                if (++tuples > budget.limits.maxAssignments) assignmentLimit()
            }
            if (cage.operators == listOf(ACTION_NONE)) {
                tuples += rows.size
                if (tuples > budget.limits.maxAssignments) assignmentLimit()
            }
            rows
        }
        initialPositionalAssignments = tuples
        initialProjectedCandidates = initialTuples.withIndex().sumOf { (index, rows) ->
            val byPosition = Array(puzzle.cages[index].cells.size) { mutableSetOf<Int>() }
            for (row in rows) {
                budget.check()
                row.forEachIndexed { i, digit -> byPosition[i] += digit }
            }
            byPosition.sumOf { it.size }
        }
        initialUnorderedAssignments = initialTuples.sumOf { rows ->
            rows.map { budget.check(); it.sorted() }.toSet().size
        }
    }

    val steps get() = witnesses.size
    fun domain(cell: Int): Set<Int> = domains[cell]
    fun hasPlacement(cell: Int): Boolean = placements[cell] != null
    fun cellsIn(line: ProofLine): List<Int> = lines[line].orEmpty()
    fun proof(): DeductionProof = DeductionProof(PROOF_VERSION, fingerprint, immutableList(witnesses))

    fun metrics(): DeductionMetrics {
        val givens = puzzle.cages.filter { it.operators == listOf(ACTION_NONE) }.map { it.cells.single() }.toSet()
        val reductions = mutableMapOf<String, Int>()
        var drought = 0
        var longestDrought = 0
        for (witness in witnesses) {
            if (witness.placement?.let { it.cell !in givens } == true) drought = 0 else drought++
            longestDrought = maxOf(longestDrought, drought)
            val eliminated = witness.domainsAfter.entries.sumOf { (cell, after) ->
                witness.domainsBefore.getValue(cell).size - after.size
            }
            reductions.merge(witness.strategyId, eliminated, Int::plus)
        }
        val downstream = Array(witnesses.size) { BitSet(puzzle.size) }
        var maximumLeverage = 0
        var crossRuleEdges = 0
        for (index in witnesses.indices.reversed()) {
            val step = witnesses[index]
            maximumLeverage = maxOf(maximumLeverage, downstream[index].cardinality())
            step.placement?.let { if (it.cell !in givens) downstream[index].set(it.cell) }
            for (dependency in step.dependencies) {
                downstream[dependency].or(downstream[index])
                if (witnesses[dependency].strategyId != step.strategyId) crossRuleEdges++
            }
        }
        return DeductionMetrics(
            puzzle.size * digits.size,
            domains.sumOf { it.size },
            initialPositionalAssignments,
            initialUnorderedAssignments,
            depths.maxOrNull() ?: 0,
            placements.indices.count { it !in givens && placements[it] != null },
            longestDrought,
            witnesses.groupingBy { it.strategyId }.eachCount(),
            reductions,
            budget.checkpoints,
            budget.elapsedMillis,
            initialProjectedCandidates,
            maximumLeverage,
            crossRuleEdges,
        )
    }

    fun isDeduced(): Boolean {
        checkConsistency()
        if (placements.any { it == null }) return false
        if (!puzzle.isComplete(placements.toList())) contradiction("Final placements violate public constraints")
        return true
    }

    fun checkConsistency() {
        for ((line, cells) in lines) {
            budget.check()
            val fixed = cells.mapNotNull { domains[it].singleOrNull() }
            if (fixed.size != fixed.toSet().size) contradiction("Repeated forced digit in $line")
            if (cells.size == digits.size && digits.any { digit -> cells.none { digit in domains[it] } }) {
                contradiction("Required digit has no support in $line")
            }
        }
        for (index in puzzle.cages.indices) {
            budget.check()
            if (tuples(index).rows.isEmpty()) contradiction("Cage $index has no assignment")
        }
    }

    fun advance(premise: DeductionPremise): Boolean = advance(premise) { true }

    fun advance(premise: DeductionPremise, accept: (DeductionWitness) -> Boolean): Boolean {
        val witness = derive(premise) ?: return false
        if (!accept(witness)) return false
        commit(witness)
        return true
    }

    internal fun replay(witness: DeductionWitness): Boolean {
        val derived = derive(witness.premise) ?: return false
        if (derived != witness) return false
        commit(derived)
        return true
    }

    private fun commit(witness: DeductionWitness) {
        budget.check()
        if (steps >= budget.limits.maxSteps) {
            throw DeductionInterrupted(DeductionStatus.Inconclusive, "Proof step budget exhausted", limitReached = true)
        }
        for ((cell, after) in witness.domainsAfter) {
            domains[cell] = after
            lastChange[cell] = steps
        }
        witness.placement?.let { placements[it.cell] = it.digit }
        depths += 1 + (witness.dependencies.maxOfOrNull { depths[it] } ?: 0)
        witnesses += witness
    }

    private fun derive(premise: DeductionPremise): DeductionWitness? {
        budget.check()
        return when (premise) {
            is DeductionPremise.Singleton -> {
                val value = domains.getOrNull(premise.cell)?.singleOrNull() ?: return null
                if (hasPlacement(premise.cell)) return null
                witness(premise, listOf(premise.cell), placement = Placement(premise.cell, value))
            }
            is DeductionPremise.FixedPeer -> {
                val line = cellsIn(premise.line)
                if (premise.cell !in line) return null
                val digit = domain(premise.cell).singleOrNull() ?: return null
                val others = line.filter { it != premise.cell }
                witness(premise, line, allowed = others.associateWith { domain(it) - digit })
            }
            is DeductionPremise.CageSupport -> {
                val cage = puzzle.cages.getOrNull(premise.cage) ?: return null
                val rows = tuples(premise.cage).rows
                witness(premise, cage.cells, listOf(premise.cage), projection(cage.cells, rows))
            }
            is DeductionPremise.LineSingle -> {
                val line = fullLine(premise.line) ?: return null
                if (premise.digit !in digits) return null
                val only = line.singleOrNull { premise.digit in domain(it) } ?: return null
                witness(premise, line, allowed = mapOf(only to setOf(premise.digit)))
            }
            is DeductionPremise.NakedSubset -> nakedSubset(premise)
            is DeductionPremise.HiddenSubset -> hiddenSubset(premise)
            is DeductionPremise.CageForcesLineDigit -> cageForcesLineDigit(premise)
            is DeductionPremise.LineForcesCageDigit -> lineForcesCageDigit(premise)
            is DeductionPremise.CrossCageSupport -> crossCageSupport(premise)
            is DeductionPremise.Fish -> fish(premise)
            is DeductionPremise.AllDifferent, is DeductionPremise.CageJoin, is DeductionPremise.LineTotal,
            is DeductionPremise.Wing, is DeductionPremise.CageComplement, is DeductionPremise.CellCagePair -> {
                val effect = expanded.derive(premise) ?: return null
                witness(effect.premise, effect.scope, effect.cages, effect.allowed)
            }
        }
    }

    private val expanded by lazy(LazyThreadSafetyMode.NONE) {
        ExpandedProofRules(puzzle, budget, ::cellsIn, ::domain, { tuples(it).rows })
    }

    private fun nakedSubset(premise: DeductionPremise.NakedSubset): DeductionWitness? {
        val line = cellsIn(premise.line)
        val selected = premise.cells.toSet()
        if (selected.size !in 2..4 || selected.size != premise.cells.size || !line.containsAll(selected)) return null
        if (selected.any { domain(it).size !in 2..selected.size }) return null
        val union = selected.flatMap { domain(it) }.toSet()
        if (union.size != selected.size) return null
        val others = line.filter { it !in selected }
        return witness(premise.copy(cells = immutableList(selected.sorted())), line, allowed = others.associateWith { domain(it) - union })
    }

    private fun hiddenSubset(premise: DeductionPremise.HiddenSubset): DeductionWitness? {
        val line = fullLine(premise.line) ?: return null
        val selected = premise.digits
        if (selected.size !in 2..4 || !digits.containsAll(selected)) return null
        if (selected.any { digit -> line.none { digit in domain(it) } }) return null
        val cells = line.filter { cell -> domain(cell).any { it in selected } }
        if (cells.size != selected.size) return null
        val canonical = premise.copy(digits = Collections.unmodifiableSet(selected.toSet()))
        return witness(canonical, line, allowed = cells.associateWith { domain(it).intersect(selected) })
    }

    private fun cageForcesLineDigit(premise: DeductionPremise.CageForcesLineDigit): DeductionWitness? {
        val cage = puzzle.cages.getOrNull(premise.cage) ?: return null
        val line = cellsIn(premise.line)
        val indices = cage.cells.indices.filter { cage.cells[it] in line }
        val targets = line.filter { it !in cage.cells && premise.digit in domain(it) }
        if (indices.isEmpty() || targets.isEmpty()) return null
        val rows = tuples(premise.cage).rows
        if (rows.isEmpty() || rows.any { row -> indices.none { row[it] == premise.digit } }) return null
        return witness(premise, line + cage.cells, listOf(premise.cage), targets.associateWith { domain(it) - premise.digit })
    }

    private fun lineForcesCageDigit(premise: DeductionPremise.LineForcesCageDigit): DeductionWitness? {
        val cage = puzzle.cages.getOrNull(premise.cage) ?: return null
        val line = fullLine(premise.line) ?: return null
        val positions = line.filter { premise.digit in domain(it) }
        if (positions.isEmpty() || !cage.cells.containsAll(positions)) return null
        val indices = cage.cells.indices.filter { cage.cells[it] in positions }
        val rows = tuples(premise.cage).rows.filter { row -> indices.any { row[it] == premise.digit } }
        return witness(premise, line + cage.cells, listOf(premise.cage), projection(cage.cells, rows))
    }

    private fun crossCageSupport(premise: DeductionPremise.CrossCageSupport): DeductionWitness? {
        if (premise.target == premise.supporting) return null
        val target = puzzle.cages.getOrNull(premise.target) ?: return null
        val supporting = puzzle.cages.getOrNull(premise.supporting) ?: return null
        val edges = target.cells.indices.flatMap { a ->
            supporting.cells.indices.filter { b -> shareLine(target.cells[a], supporting.cells[b]) }.map { b -> a to b }
        }
        if (edges.isEmpty()) return null
        val first = tuples(premise.target).rows
        val second = tuples(premise.supporting).rows
        if (first.size.toLong() * second.size > MAX_PAIR_PRODUCT) return null
        val supported = first.filter { a ->
            second.any { b ->
                budget.check()
                edges.all { (i, j) -> a[i] != b[j] }
            }
        }
        return witness(
            premise, target.cells + supporting.cells, listOf(premise.target, premise.supporting),
            projection(target.cells, supported),
        )
    }

    private fun fish(premise: DeductionPremise.Fish): DeductionWitness? {
        val bases = premise.baseLines.toSet()
        if (bases.size !in 2..3 || bases.size != premise.baseLines.size || premise.digit !in digits) return null
        val baseCells = bases.map { fullLine(ProofLine(premise.axis, it)) ?: return null }
        val positions = baseCells.map { line -> line.filter { premise.digit in domain(it) } }
        if (positions.any { it.size < 2 }) return null
        val covers = positions.flatten().map { coordinate(it, opposite(premise.axis)) }.toSet()
        if (covers.size != bases.size) return null
        val targets = covers.flatMap { cellsIn(ProofLine(opposite(premise.axis), it)) }
            .filter { coordinate(it, premise.axis) !in bases }
        val canonical = premise.copy(baseLines = immutableList(bases.sorted()))
        return witness(canonical, baseCells.flatten() + targets, allowed = targets.associateWith { domain(it) - premise.digit })
    }

    private fun fullLine(line: ProofLine): List<Int>? = cellsIn(line).takeIf { it.size == digits.size }

    private fun coordinate(cell: Int, axis: LineAxis): Int =
        if (axis == LineAxis.Row) cell / puzzle.width else cell % puzzle.width

    private fun opposite(axis: LineAxis) = if (axis == LineAxis.Row) LineAxis.Column else LineAxis.Row

    private fun shareLine(a: Int, b: Int): Boolean =
        a / puzzle.width == b / puzzle.width || a % puzzle.width == b % puzzle.width

    private fun tuples(index: Int): TupleView {
        val cells = puzzle.cages[index].cells
        val signature = cells.map { domain(it) }
        cachedTuples[index]?.let { if (it.domains == signature) return it }
        val rows = initialTuples[index].filter { row ->
            budget.check()
            row.indices.all { row[it] in signature[it] }
        }
        return TupleView(signature, rows).also { cachedTuples[index] = it }
    }

    private fun projection(cells: List<Int>, assignments: List<IntArray>): Map<Int, Set<Int>> {
        if (assignments.isEmpty()) contradiction("Local projection has no assignment")
        val options = cells.map { mutableSetOf<Int>() }
        for (assignment in assignments) {
            budget.check()
            assignment.forEachIndexed { i, digit -> options[i] += digit }
        }
        return cells.indices.associate { cells[it] to options[it] }
    }

    private fun witness(
        premise: DeductionPremise,
        scope: List<Int>,
        cages: List<Int> = emptyList(),
        allowed: Map<Int, Set<Int>> = emptyMap(),
        placement: Placement? = null,
    ): DeductionWitness? {
        val changes = allowed.mapNotNull { (cell, candidates) ->
            val reduced = domain(cell).intersect(candidates)
            if (reduced.isEmpty()) contradiction("Deduction leaves cell $cell without a candidate")
            if (reduced == domain(cell)) null else cell to Collections.unmodifiableSet(reduced)
        }.toMap()
        if (changes.isEmpty() && placement == null) return null
        val cells = scope.distinct().sorted()
        return DeductionWitness(
            premise.rule,
            premise,
            Collections.unmodifiableSet(cells.map { coordinate(it, LineAxis.Row) }.toSet()),
            Collections.unmodifiableSet(cells.map { coordinate(it, LineAxis.Column) }.toSet()),
            Collections.unmodifiableMap(cells.associateWith { domain(it) }),
            Collections.unmodifiableMap(cages.associateWith { tuples(it).evidence }),
            Collections.unmodifiableMap(changes),
            placement,
            Collections.unmodifiableSet(cells.mapNotNull { lastChange[it].takeIf { previous -> previous >= 0 } }.toSet()),
        )
    }

    private fun assignmentLimit(): Nothing =
        throw DeductionInterrupted(DeductionStatus.Inconclusive, "Positional assignment budget exhausted", limitReached = true)

    private fun contradiction(reason: String): Nothing = throw DeductionInterrupted(DeductionStatus.Contradictory, reason)
}

fun PublicPuzzle.proofIdentity(): String = buildString {
    append(width).append('x').append(height).append(':').append(digits.joinToString(","))
    for (cage in cages) {
        append(';').append(cage.cells.joinToString(",")).append(':').append(cage.target)
        append(':').append(cage.operators.joinToString(",") { it.name })
    }
}.sha256()

private fun String.sha256(): String =
    MessageDigest.getInstance("SHA-256").digest(toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

private fun <T> immutableList(items: Collection<T>): List<T> = Collections.unmodifiableList(items.toList())
