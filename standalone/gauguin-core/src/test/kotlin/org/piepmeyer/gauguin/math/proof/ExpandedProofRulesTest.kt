package org.piepmeyer.gauguin.math.proof

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridCageAction.*
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.assignments
import org.piepmeyer.gauguin.options.DigitSetting
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant

private val firstRow = ProofLine(LineAxis.Row, 0)

class ExpandedProofRulesTest : FunSpec({
    test("matching certifies a five-cell Hall reservation beyond the Phase 2 subset span") {
        val n = 6
        val clues = listOf(ExpandedClue((0..4).toList(), ACTION_ADD, 15)) +
            (n until n * n).map { ExpandedClue(listOf(it), ACTION_NONE, (it / n + it % n) % n + 1) }
        val puzzle = public(n, clues)
        val state = session(puzzle)
        val premise = DeductionPremise.AllDifferent(firstRow)
        state.advance(premise) shouldBe false
        state.advance(DeductionPremise.CageSupport(0)) shouldBe true
        state.advance(premise.copy(line = ProofLine(LineAxis.Row, n))) shouldBe false
        state.advance(premise) shouldBe true
        state.domain(5) shouldBe setOf(6)
        audit(puzzle, state)
    }

    test("matching applies at-most-once on a shorter line and detects Hall deficiency") {
        val puzzle = public(4, listOf(add(0, 1, 3)), width = 3)
        val state = session(puzzle)
        state.advance(DeductionPremise.CageSupport(0)) shouldBe true
        state.advance(DeductionPremise.AllDifferent(firstRow)) shouldBe true
        state.domain(2) shouldBe setOf(3, 4)
        audit(puzzle, state)

        val bad = public(4, listOf(add(0, 4, 3), add(1, 5, 3), add(2, 6, 3)))
        val incompatible = session(bad)
        for (id in 0..2) incompatible.advance(DeductionPremise.CageSupport(id)) shouldBe true
        val thrown = runCatching { incompatible.advance(DeductionPremise.AllDifferent(firstRow)) }.exceptionOrNull()
        (thrown as? DeductionInterrupted)?.status shouldBe DeductionStatus.Contradictory
        ReferenceDeductionOracle(bad).completeSolutions().size shouldBe 0
    }

    test("a three-cage join removes support that survives separate pairwise checks") {
        val puzzle = public(4, listOf(add(7, 6, 4), add(11, 13, 5), add(0, 5, 7)))
        val pair = session(puzzle)
        for (id in 0..2) pair.advance(DeductionPremise.CageSupport(id))
        pair.advance(DeductionPremise.CrossCageSupport(1, 0)) shouldBe false
        pair.advance(DeductionPremise.CrossCageSupport(1, 2)) shouldBe false
        (1 in pair.domain(11)) shouldBe true
        pair.advance(DeductionPremise.CageJoin(listOf(0, 0, 2))) shouldBe false
        pair.advance(DeductionPremise.CageJoin(listOf(0, 1, 3, 99))) shouldBe false
        pair.advance(DeductionPremise.CageJoin(listOf(2, 1, 0))) shouldBe true
        (1 in pair.domain(11)) shouldBe false
        audit(puzzle, pair)
    }

    test("a four-cage join checks simultaneous support beyond all three-cage projections") {
        val puzzle = public(4, listOf(add(4, 11, 4), add(7, 2, 6), add(13, 10, 7), add(3, 9, 5)))
        for (excluded in 1..3) {
            val smaller = session(puzzle)
            for (id in 0..3) smaller.advance(DeductionPremise.CageSupport(id))
            smaller.advance(DeductionPremise.CageJoin((0..3).filter { it != excluded }))
            (1 in smaller.domain(4)) shouldBe true
        }
        val state = session(puzzle)
        state.advance(DeductionPremise.CageJoin((0..3).toList())) shouldBe true
        state.domain(4) shouldBe setOf(2, 3)
        audit(puzzle, state)
    }

    for (relation in TotalRelation.entries) {
        test("line total $relation checks the full window and preserves all reference solutions") {
            val puzzle = public(4, listOf(add(0, 4, 5)) + (1..3).map { ExpandedClue(listOf(it), ACTION_NONE, it + 1) })
            val state = session(puzzle)
            val premise = DeductionPremise.LineTotal(listOf(firstRow), 0, relation)
            state.advance(premise.copy(lines = listOf(firstRow, ProofLine(LineAxis.Column, 0)))) shouldBe false
            state.advance(premise.copy(lines = listOf(firstRow, firstRow))) shouldBe false
            state.advance(premise.copy(cage = 99)) shouldBe false
            state.advance(premise) shouldBe true
            state.domain(0) shouldBe if (relation == TotalRelation.Parity) setOf(1, 3) else setOf(1)
            audit(puzzle, state)

            val short = session(public(4, emptyList(), width = 3))
            short.advance(premise) shouldBe false
        }
    }

    test("digit occurrence totals share the same checked projection and require valid counted digits") {
        val puzzle = public(4, listOf(add(0, 4, 5)) + (1..3).map { ExpandedClue(listOf(it), ACTION_NONE, it + 1) })
        val state = session(puzzle)
        val premise = DeductionPremise.LineTotal(listOf(firstRow), 0, TotalRelation.Exact, setOf(1, 2))
        state.advance(premise.copy(countedDigits = setOf(1, 5))) shouldBe false
        state.advance(premise) shouldBe true
        state.domain(0) shouldBe setOf(1, 2)
        audit(puzzle, state)
    }

    test("composed wing requires different pivot links and a visible common peer") {
        val puzzle = public(4, listOf(add(0, 6, 3), ExpandedClue(listOf(1, 7), ACTION_MULTIPLY, 3), ExpandedClue(listOf(4, 8), ACTION_MULTIPLY, 6)))
        val state = session(puzzle)
        for (id in 0..2) state.advance(DeductionPremise.CageSupport(id)) shouldBe true
        val premise = DeductionPremise.Wing(0, listOf(1, 4))
        state.advance(premise.copy(wings = listOf(1, 1))) shouldBe false
        state.advance(premise.copy(wings = listOf(1, 7))) shouldBe false
        state.advance(premise) shouldBe true
        state.domain(5) shouldBe setOf(1, 2, 4)
        audit(puzzle, state)
    }

    test("cage complement requires every positional assignment to use opposite pair members") {
        val puzzle = public(3, listOf(add(0, 4, 3)))
        val state = session(puzzle)
        state.advance(DeductionPremise.CageSupport(0)) shouldBe true
        val premise = DeductionPremise.CageComplement(0, listOf(0, 4))
        state.advance(premise.copy(cells = listOf(0, 1))) shouldBe false
        state.advance(premise) shouldBe true
        state.domain(1) shouldBe setOf(3)
        state.domain(3) shouldBe setOf(3)
        audit(puzzle, state)
    }

    test("the cage-assisted hidden pair consumes both digits across disjoint positions") {
        val puzzle = public(4, listOf(add(0, 4, 3), add(1, 2, 5)))
        val state = session(puzzle)
        state.advance(DeductionPremise.CageSupport(0)) shouldBe true
        val premise = DeductionPremise.CellCagePair(firstRow, 0, 1)
        state.advance(premise.copy(cage = 0)) shouldBe false
        state.advance(premise.copy(cage = 2)) shouldBe false
        state.advance(premise) shouldBe true
        state.domain(3) shouldBe setOf(3, 4)
        audit(puzzle, state)
    }

    test("independent positional enumeration agrees for the positive and zero-origin decimal operators") {
        for (zero in listOf(false, true)) {
            for (shown in listOf(false, true)) {
                for (op in listOf(ACTION_ADD, ACTION_SUBTRACT, ACTION_MULTIPLY, ACTION_DIVIDE)) {
                    for (target in 0..6) {
                        val puzzle = public(3, listOf(ExpandedClue(listOf(0, 1), op, target)), zero = zero, shown = shown)
                        val reference = ReferenceDeductionOracle(puzzle)
                        puzzle.assignments(puzzle.cages.first()).map { it.toList() } shouldBe reference.tuples(0)
                    }
                }
            }
        }
        val puzzle = public(3, listOf(ExpandedClue(listOf(0, 1), ACTION_DIVIDE, 0)), zero = true)
        val state = session(puzzle)
        state.advance(DeductionPremise.CageForcesLineDigit(0, firstRow, 0)) shouldBe true
        (0 in state.domain(2)) shouldBe false
        audit(puzzle, state)
    }

    test("replay rejects stale or fabricated evidence for an expanded rule") {
        val puzzle = public(4, listOf(add(0, 4, 5)) + (1..3).map { ExpandedClue(listOf(it), ACTION_NONE, it + 1) })
        val state = session(puzzle)
        state.advance(DeductionPremise.CageSupport(1)) shouldBe true
        state.advance(DeductionPremise.LineTotal(listOf(firstRow), 0, TotalRelation.Exact)) shouldBe true
        val proof = state.proof()
        val witness = proof.witnesses.last()
        val verifier = PositiveProofVerifier()
        val stale = proof.copy(witnesses = listOf(witness))
        verifier.replay(puzzle, stale).status shouldBe DeductionStatus.InvalidProof
        val fabricated = proof.copy(witnesses = proof.witnesses.dropLast(1) + witness.copy(domainsAfter = mapOf(0 to setOf(4))))
        verifier.replay(puzzle, fabricated).status shouldBe DeductionStatus.InvalidProof
        audit(puzzle, state)
    }
})

private data class ExpandedClue(val cells: List<Int>, val op: GridCageAction, val target: Int)
private fun add(a: Int, b: Int, sum: Int) = ExpandedClue(listOf(a, b), ACTION_ADD, sum)

private fun public(height: Int, clues: List<ExpandedClue>, width: Int = height, zero: Boolean = false, shown: Boolean = true): PublicPuzzle {
    val digits = if (zero) DigitSetting.FIRST_DIGIT_ZERO else DigitSetting.FIRST_DIGIT_ONE
    val variant = GameVariant(GridSize(width, height), GameOptionsVariant.createClassic(digits).copy(showOperators = shown))
    val grid = Grid(variant)
    val occupied = clues.flatMap { it.cells }.toSet()
    val all = clues + grid.cells.indices.filter { it !in occupied }.map { ExpandedClue(listOf(it), ACTION_SINGLE_ALL_POSSIBLES, 0) }
    all.forEachIndexed { index, clue ->
        val cage = GridCage(index, shown, clue.op, GridCageType.SINGLE)
        cage.result = clue.target
        clue.cells.forEach { cage.addCell(grid.getCell(it)) }
        grid.addCage(cage)
    }
    return checkNotNull(PublicPuzzle.fromGrid(grid))
}

private fun limits(puzzle: PublicPuzzle) = DeductionLimits(
    profile = if (0 in puzzle.digits) DeductionProfile.LegacyZeroOrigin else DeductionProfile.PositiveDecimal,
)

private suspend fun session(puzzle: PublicPuzzle) = ProofSession(puzzle, ProofBudget.start(limits(puzzle)))

private suspend fun audit(puzzle: PublicPuzzle, state: ProofSession) {
    val proof = state.proof()
    val replay = PositiveProofVerifier().replay(puzzle, proof, limits(puzzle))
    replay.status shouldBe DeductionStatus.VerifiedPrefix
    replay.verifiedSteps shouldBe proof.witnesses.size
    check(ReferenceDeductionOracle(puzzle).audit(proof) > 0)
}
