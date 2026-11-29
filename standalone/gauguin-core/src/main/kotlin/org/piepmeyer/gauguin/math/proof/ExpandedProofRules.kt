package org.piepmeyer.gauguin.math.proof

import org.piepmeyer.gauguin.math.PublicPuzzle
import java.util.Collections

private const val MAX_JOIN_PRODUCT = 12_000L

internal data class RuleEffect(
    val premise: DeductionPremise,
    val scope: List<Int>,
    val allowed: Map<Int, Set<Int>>,
    val cages: List<Int> = emptyList(),
)

/** These rules return local implications. The existing kernel owns all state changes and witnesses. */
internal class ExpandedProofRules(
    private val puzzle: PublicPuzzle,
    private val budget: ProofBudget,
    private val lineCells: (ProofLine) -> List<Int>,
    private val domain: (Int) -> Set<Int>,
    private val tuples: (Int) -> List<IntArray>,
) {
    fun derive(premise: DeductionPremise): RuleEffect? = when (premise) {
        is DeductionPremise.AllDifferent -> matching(premise)
        is DeductionPremise.CageJoin -> cageJoin(premise)
        is DeductionPremise.LineTotal -> lineTotal(premise)
        is DeductionPremise.Wing -> wing(premise)
        is DeductionPremise.CageComplement -> cageComplement(premise)
        is DeductionPremise.CellCagePair -> cellCagePair(premise)
        else -> null
    }

    private fun matching(premise: DeductionPremise.AllDifferent): RuleEffect? {
        val cells = lineCells(premise.line)
        if (cells.size < 2) return null
        val order = cells.indices.sortedBy { domain(cells[it]).size }
        val firstDigit = puzzle.digits.first()

        fun canMatch(forcedCell: Int = -1, forcedDigit: Int = -1): Boolean {
            val owners = IntArray(puzzle.digits.size) { -1 }
            if (forcedCell >= 0) owners[forcedDigit - firstDigit] = forcedCell

            fun augment(cell: Int, visited: BooleanArray): Boolean {
                for (digit in domain(cells[cell])) {
                    budget.check()
                    val index = digit - firstDigit
                    if (digit == forcedDigit || visited[index]) continue
                    visited[index] = true
                    val previous = owners[index]
                    if (previous == -1 || augment(previous, visited)) {
                        owners[index] = cell
                        return true
                    }
                }
                return false
            }

            return order.all { it == forcedCell || augment(it, BooleanArray(owners.size)) }
        }

        if (!canMatch()) contradiction("No all-different matching for ${premise.line}")
        val allowed = cells.indices.associate { index ->
            cells[index] to domain(cells[index]).filter { canMatch(index, it) }.toSet()
        }
        return RuleEffect(premise, cells, allowed)
    }

    private data class Edge(val previous: Int, val previousPosition: Int, val currentPosition: Int)

    private fun cageJoin(premise: DeductionPremise.CageJoin): RuleEffect? {
        if (premise.cages.size !in 3..4) return null
        val ids = premise.cages.distinct().sorted()
        if (ids.size != premise.cages.size) return null
        val cells = ids.map { puzzle.cages.getOrNull(it)?.cells ?: return null }
        val edges = cells.indices.map { current ->
            (0 until current).flatMap { previous ->
                cells[previous].indices.flatMap { a ->
                    cells[current].indices.filter { b -> see(cells[previous][a], cells[current][b]) }.map { b ->
                        Edge(previous, a, b)
                    }
                }
            }
        }
        val reached = mutableSetOf(0)
        repeat(cells.size - 1) {
            for (current in cells.indices) {
                for (edge in edges[current]) {
                    if (current in reached || edge.previous in reached) {
                        reached += current
                        reached += edge.previous
                    }
                }
            }
        }
        if (reached.size != cells.size) return null

        val relations = ids.map(tuples)
        var product = 1L
        for (rows in relations) {
            if (rows.isEmpty()) contradiction("One joined cage has no supported tuple")
            product *= rows.size
            if (product > MAX_JOIN_PRODUCT) return null
        }
        val supported = cells.flatten().associateWith { mutableSetOf<Int>() }
        val selected = arrayOfNulls<IntArray>(cells.size)
        var any = false
        fun visit(index: Int) {
            if (index == cells.size) {
                any = true
                cells.forEachIndexed { cage, positions ->
                    positions.forEachIndexed { position, cell -> supported.getValue(cell) += selected[cage]!![position] }
                }
                return
            }
            for (row in relations[index]) {
                budget.check()
                if (edges[index].any { edge -> selected[edge.previous]!![edge.previousPosition] == row[edge.currentPosition] }) continue
                selected[index] = row
                visit(index + 1)
            }
        }
        visit(0)
        if (!any) contradiction("Joined cages have no simultaneous support")
        val canonical = premise.copy(cages = Collections.unmodifiableList(ids))
        return RuleEffect(canonical, cells.flatten(), supported, ids)
    }

    private data class Projection(val id: Int, val cells: List<Int>, val rows: List<IntArray>, val totals: List<Int>)

    private fun lineTotal(premise: DeductionPremise.LineTotal): RuleEffect? {
        val axis = premise.lines.firstOrNull()?.axis ?: return null
        val maxLines = if (axis == LineAxis.Row) puzzle.height else puzzle.width
        if (premise.lines.size > 3 && premise.lines.size != maxLines) return null
        if (premise.lines.toSet().size != premise.lines.size || premise.lines.any { it.axis != axis }) return null
        if (premise.countedDigits.size > 2 || !puzzle.digits.containsAll(premise.countedDigits)) return null
        val lines = premise.lines.sortedBy { it.index }
        val selected = lines.map(lineCells)
        if (selected.any { it.size != puzzle.digits.size }) return null
        val region = selected.flatten().toSet()
        val targetCells = puzzle.cages.getOrNull(premise.cage)?.cells ?: return null
        if (targetCells.none { it in region }) return null

        fun weight(digit: Int): Int =
            if (premise.countedDigits.isEmpty()) digit else if (digit in premise.countedDigits) 1 else 0

        val total = puzzle.digits.sumOf(::weight) * lines.size
        val projections = puzzle.cages.mapIndexedNotNull { id, cage ->
            val indices = cage.cells.indices.filter { cage.cells[it] in region }
            if (indices.isEmpty()) return@mapIndexedNotNull null
            val rows = tuples(id)
            if (rows.isEmpty()) contradiction("One projected cage has no supported tuple")
            Projection(id, cage.cells, rows, rows.map { row ->
                budget.check()
                indices.sumOf { weight(row[it]) }
            })
        }
        val target = projections.single { it.id == premise.cage }
        val others = projections.filter { it.id != premise.cage }
        val supportedTotals = when (premise.relation) {
            TotalRelation.Interval -> {
                val low = others.sumOf { it.totals.min() }
                val high = others.sumOf { it.totals.max() }
                target.totals.filter { total - it in low..high }.toSet()
            }
            TotalRelation.Exact, TotalRelation.Parity -> {
                val parity = premise.relation == TotalRelation.Parity
                fun key(value: Int) = if (parity) value and 1 else value
                var sums = setOf(0)
                for (projection in others) {
                    val options = projection.totals.map(::key).toSet()
                    val updated = mutableSetOf<Int>()
                    for (known in sums) {
                        for (option in options) {
                            budget.check()
                            updated += key(known + option)
                        }
                    }
                    sums = updated
                }
                target.totals.filter { key(total - it) in sums }.toSet()
            }
        }
        val survivors = target.rows.filterIndexed { index, _ -> target.totals[index] in supportedTotals }
        if (survivors.isEmpty()) contradiction("Cage projection cannot meet the required line total")
        val allowed = target.cells.indices.associate { index ->
            target.cells[index] to survivors.map { it[index] }.toSet()
        }
        val canonical = premise.copy(
            lines = Collections.unmodifiableList(lines),
            countedDigits = Collections.unmodifiableSet(premise.countedDigits.toSortedSet()),
        )
        return RuleEffect(canonical, projections.flatMap { it.cells }, allowed, projections.map { it.id })
    }

    private fun wing(premise: DeductionPremise.Wing): RuleEffect? {
        if (premise.wings.size != 2) return null
        val (a, b) = premise.wings.sorted()
        if (!validDistinct(premise.pivot, a, b) || !see(premise.pivot, a) || !see(premise.pivot, b)) return null
        val pivot = domain(premise.pivot)
        val left = domain(a)
        val right = domain(b)
        if (pivot.size != 2 || left.size != 2 || right.size != 2) return null
        val leftLink = left.intersect(pivot).singleOrNull() ?: return null
        val rightLink = right.intersect(pivot).singleOrNull() ?: return null
        if (leftLink == rightLink) return null
        val digit = left.intersect(right).singleOrNull() ?: return null
        if (digit in pivot) return null
        val targets = commonPeers(a, b).filter { it != premise.pivot }
        return RuleEffect(
            premise.copy(wings = Collections.unmodifiableList(listOf(a, b))),
            listOf(premise.pivot, a, b) + targets,
            targets.associateWith { domain(it) - digit },
        )
    }

    private fun cageComplement(premise: DeductionPremise.CageComplement): RuleEffect? {
        if (premise.cells.size != 2) return null
        val (a, b) = premise.cells.sorted()
        if (!validDistinct(a, b) || see(a, b)) return null
        val cage = puzzle.cages.getOrNull(premise.cage) ?: return null
        val i = cage.cells.indexOf(a)
        val j = cage.cells.indexOf(b)
        if (i < 0 || j < 0) return null
        val pair = domain(a)
        if (pair.size != 2 || domain(b) != pair) return null
        val rows = tuples(premise.cage)
        if (rows.isEmpty() || rows.any { it[i] == it[j] }) return null
        val targets = commonPeers(a, b)
        return RuleEffect(
            premise.copy(cells = Collections.unmodifiableList(listOf(a, b))),
            cage.cells + targets,
            targets.associateWith { domain(it) - pair },
            listOf(premise.cage),
        )
    }

    private fun cellCagePair(premise: DeductionPremise.CellCagePair): RuleEffect? {
        val cage = puzzle.cages.getOrNull(premise.cage) ?: return null
        val line = lineCells(premise.line)
        if (premise.cell !in line || premise.cell in cage.cells) return null
        val pair = domain(premise.cell)
        if (pair.size != 2) return null
        val indices = cage.cells.indices.filter { cage.cells[it] in line }
        if (indices.isEmpty()) return null
        val rows = tuples(premise.cage)
        if (rows.isEmpty() || rows.any { row -> indices.none { row[it] in pair } }) return null
        val targets = line.filter { it != premise.cell && it !in cage.cells }
        return RuleEffect(premise, line + cage.cells, targets.associateWith { domain(it) - pair }, listOf(premise.cage))
    }

    private fun validDistinct(vararg cells: Int): Boolean =
        cells.size == cells.toSet().size && cells.all { it in 0 until puzzle.size }

    private fun commonPeers(a: Int, b: Int): List<Int> =
        (0 until puzzle.size).filter { it != a && it != b && see(it, a) && see(it, b) }

    private fun see(a: Int, b: Int): Boolean =
        a / puzzle.width == b / puzzle.width || a % puzzle.width == b % puzzle.width

    private fun contradiction(detail: String): Nothing = throw DeductionInterrupted(DeductionStatus.Contradictory, detail)
}
