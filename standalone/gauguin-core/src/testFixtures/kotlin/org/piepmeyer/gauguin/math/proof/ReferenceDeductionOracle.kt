package org.piepmeyer.gauguin.math.proof

import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.math.PublicPuzzle
import java.math.BigInteger
import java.security.MessageDigest

/**
 * Small-board test oracle. Cartesian tuples, unbounded-integer arithmetic and a separate
 * Latin enumerator are used only in tests. Exhausting the safety budget fails the audit.
 */
class ReferenceDeductionOracle(private val puzzle: PublicPuzzle, private val maxWork: Int = 300_000) {
    init {
        require(puzzle.width <= 6 && puzzle.height <= 6 && maxWork > 0)
    }

    private var work = 0
    private val owner = IntArray(puzzle.size)
    private val relations: List<List<List<Int>>> = puzzle.cages.mapIndexed { id, cage ->
        cage.cells.forEach { owner[it] = id }
        val indices = IntArray(cage.cells.size)
        val feasible = mutableListOf<List<Int>>()
        while (true) {
            spend()
            val positions = indices.map { puzzle.digits[it] }
            val local = cage.cells.zip(positions)
            val rows = local.groupBy { (cell, _) -> cell / puzzle.width }
            val cols = local.groupBy { (cell, _) -> cell % puzzle.width }
            if ((rows.values + cols.values).all { group -> group.map { it.second }.toSet().size == group.size } &&
                cage.operators.any { matches(it, cage.target, positions) }
            ) feasible += positions

            var place = indices.lastIndex
            while (place >= 0 && ++indices[place] == puzzle.digits.size) {
                indices[place] = 0
                place--
            }
            if (place < 0) break
        }
        feasible
    }

    fun tuples(cage: Int): List<List<Int>> = relations[cage]

    fun completeSolutions(entries: List<Int?> = List(puzzle.size) { null }): List<List<Int>> {
        require(entries.size == puzzle.size)
        val value = arrayOfNulls<Int>(puzzle.size)
        val output = mutableListOf<List<Int>>()
        val choices = (0 until puzzle.size).map { cell ->
            val cage = owner[cell]
            val position = puzzle.cages[cage].cells.indexOf(cell)
            val supported = relations[cage].map { it[position] }.distinct()
            entries[cell]?.let { if (it in supported) listOf(it) else emptyList() } ?: supported
        }
        val order = choices.indices.sortedBy { choices[it].size }
        val rowUsed = List(puzzle.height) { mutableSetOf<Int>() }
        val colUsed = List(puzzle.width) { mutableSetOf<Int>() }

        fun visit(depth: Int) {
            spend()
            if (depth == puzzle.size) {
                output += value.map { it!! }
                return
            }
            val cell = order[depth]
            val row = rowUsed[cell / puzzle.width]
            val col = colUsed[cell % puzzle.width]
            val cage = owner[cell]
            val related = puzzle.cages[cage].cells
            for (digit in choices[cell]) {
                spend()
                if (digit in row || digit in col) continue
                value[cell] = digit
                if (relations[cage].any { tuple -> related.indices.all { value[related[it]] == null || value[related[it]] == tuple[it] } }) {
                    row += digit
                    col += digit
                    visit(depth + 1)
                    row -= digit
                    col -= digit
                }
                value[cell] = null
            }
        }
        visit(0)
        return output
    }

    /** Verify every effect against all complete solutions and reconstruct cage witness evidence separately. */
    fun audit(proof: DeductionProof, entries: List<Int?> = List(puzzle.size) { null }): Int {
        val solutions = completeSolutions(entries)
        check(solutions.isNotEmpty()) { "Positive proof test requires a feasible public puzzle" }
        val domains = Array(puzzle.size) { cell -> entries[cell]?.let(::setOf) ?: puzzle.digits.toSet() }
        for ((index, witness) in proof.witnesses.withIndex()) {
            witness.domainsBefore.forEach { (cell, before) ->
                check(domains[cell] == before) { "Stale domain at witness $index, cell $cell" }
            }
            witness.cageAssignments.forEach { (cage, evidence) ->
                val cells = puzzle.cages[cage].cells
                val surviving = relations[cage].filter { tuple ->
                    spend()
                    tuple.indices.all { tuple[it] in domains[cells[it]] }
                }
                val encoded = surviving.joinToString(";") { it.joinToString(",") }.toByteArray(Charsets.UTF_8)
                val digest = MessageDigest.getInstance("SHA-256").digest(encoded).joinToString("") { "%02x".format(it) }
                check(evidence == CageAssignmentEvidence(surviving.size, digest)) { "Local relation differs at witness $index" }
            }
            for (solution in solutions) {
                spend()
                witness.domainsAfter.forEach { (cell, after) ->
                    check(solution[cell] in after) { "Witness $index removed a feasible digit at cell $cell" }
                }
                witness.placement?.let {
                    check(solution[it.cell] == it.digit) { "Witness $index placed an unforced digit" }
                }
            }
            witness.domainsAfter.forEach { (cell, after) -> domains[cell] = after }
        }
        return solutions.size
    }

    private fun spend() {
        check(work++ < maxWork) { "Independent oracle work limit exhausted" }
    }

    private fun matches(operator: GridCageAction, target: Int, digits: List<Int>): Boolean {
        val expected = BigInteger.valueOf(target.toLong())
        val values = digits.map { BigInteger.valueOf(it.toLong()) }
        return when (operator) {
            GridCageAction.ACTION_NONE -> digits.singleOrNull() == target
            GridCageAction.ACTION_SINGLE_ALL_POSSIBLES -> values.size == 1
            GridCageAction.ACTION_MULTIPLY -> values.fold(BigInteger.ONE, BigInteger::multiply) == expected
            GridCageAction.ACTION_ADD -> values.fold(BigInteger.ZERO, BigInteger::add) == expected
            GridCageAction.ACTION_SUBTRACT -> values.size == 2 && (values[0] - values[1]).abs() == expected
            GridCageAction.ACTION_DIVIDE -> {
                if (values.size != 2) return false
                val low = values.min()
                val high = values.max()
                if (target == 0) low.signum() == 0 && high.signum() != 0
                else low.signum() != 0 && high.remainder(low).signum() == 0 && high.divide(low) == expected
            }
        }
    }
}
