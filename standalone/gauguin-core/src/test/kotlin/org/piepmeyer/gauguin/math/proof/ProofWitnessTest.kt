package org.piepmeyer.gauguin.math.proof

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridCageAction.*
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant
import kotlin.math.abs

private val row0 = ProofLine(LineAxis.Row, 0)

class ProofWitnessTest : FunSpec({
    test("singleton and fixed-peer witnesses require a singleton domain on the declared line") {
        val puzzle = fixture(3, listOf(Clue(listOf(0), ACTION_NONE, 1)))
        val state = session(puzzle)
        state.advance(DeductionPremise.Singleton(0)) shouldBe false
        state.advance(DeductionPremise.FixedPeer(row0, 0)) shouldBe false

        state.advance(DeductionPremise.CageSupport(0)) shouldBe true
        state.advance(DeductionPremise.Singleton(0)) shouldBe true
        state.advance(DeductionPremise.Singleton(0)) shouldBe false
        state.advance(DeductionPremise.FixedPeer(ProofLine(LineAxis.Column, 1), 0)) shouldBe false
        state.advance(DeductionPremise.FixedPeer(row0, 0)) shouldBe true
        state.domain(1) shouldBe setOf(2, 3)
        state.proof().witnesses.last().dependencies shouldBe setOf(0)
        checkPrefix(puzzle, state)
    }

    test("cage projection and single-position proofs require support and a full line") {
        val puzzle = fixture(3, listOf(Clue(listOf(0, 1), ACTION_ADD, 3)))
        val state = session(puzzle)
        state.advance(DeductionPremise.CageSupport(99)) shouldBe false
        state.advance(DeductionPremise.LineSingle(row0, 3)) shouldBe false
        state.advance(DeductionPremise.CageSupport(0)) shouldBe true
        state.advance(DeductionPremise.CageSupport(0)) shouldBe false
        state.advance(DeductionPremise.LineSingle(row0, 3)) shouldBe true
        state.domain(2) shouldBe setOf(3)
        checkPrefix(puzzle, state)

        val rectangle = fixture(
            2, listOf(Clue(listOf(0), ACTION_NONE, 1)), height = 3,
        )
        val shortLine = session(rectangle)
        shortLine.advance(DeductionPremise.CageSupport(0)) shouldBe true
        shortLine.advance(DeductionPremise.LineSingle(row0, 3)) shouldBe false
    }

    for (k in 2..4) {
        test("naked subset $k proves Hall exclusion and rejects a larger domain union") {
            val size = k + 1
            val members = (0 until k).toList()
            val puzzle = fixture(size, listOf(Clue(members, ACTION_ADD, members.sumOf { it + 1 })))
            val state = session(puzzle)
            val premise = DeductionPremise.NakedSubset(row0, members)
            state.advance(premise) shouldBe false
            state.advance(DeductionPremise.CageSupport(0)) shouldBe true
            state.advance(premise.copy(cells = members.dropLast(1) + size)) shouldBe false
            state.advance(premise) shouldBe true
            state.domain(k) shouldBe setOf(k + 1)
            checkPrefix(puzzle, state)
        }

        test("hidden subset $k restricts its support cells after all positions are checked") {
            val size = k + 2
            val puzzle = fixture(size, listOf(Clue(listOf(k, k + 1), ACTION_ADD, 2 * k + 3)))
            val state = session(puzzle)
            val premise = DeductionPremise.HiddenSubset(row0, (1..k).toSet())
            state.advance(premise) shouldBe false
            state.advance(DeductionPremise.CageSupport(0)) shouldBe true
            state.advance(premise.copy(digits = (1 until k).toSet() + size)) shouldBe false
            state.advance(premise) shouldBe true
            state.domain(0) shouldBe (1..k).toSet()
            checkPrefix(puzzle, state)
        }
    }

    test("cage to line projection requires a digit in the intersection on every surviving tuple") {
        val puzzle = fixture(3, listOf(Clue(listOf(0, 1), ACTION_ADD, 3)))
        val state = session(puzzle)
        state.advance(DeductionPremise.CageForcesLineDigit(0, row0, 3)) shouldBe false
        state.advance(DeductionPremise.CageForcesLineDigit(0, row0, 1)) shouldBe true
        state.domain(2) shouldBe setOf(2, 3)
        checkPrefix(puzzle, state)
    }

    test("line to cage projection checks every possible position before forcing its tuple") {
        val puzzle = fixture(3, listOf(
            Clue(listOf(0, 3), ACTION_ADD, 4),
            Clue(listOf(1, 2), ACTION_ADD, 5),
        ))
        val state = session(puzzle)
        val premise = DeductionPremise.LineForcesCageDigit(row0, 0, 1)
        state.advance(premise) shouldBe false
        state.advance(DeductionPremise.CageSupport(1)) shouldBe true
        state.advance(premise) shouldBe true
        state.domain(0) shouldBe setOf(1)
        state.domain(3) shouldBe setOf(3)
        checkPrefix(puzzle, state)
    }

    test("cross-cage support preserves every global solution and checks both tuple relations") {
        val puzzle = fixture(3, listOf(
            Clue(listOf(0, 1), ACTION_ADD, 3),
            Clue(listOf(3, 6), ACTION_ADD, 4),
        ))
        val state = session(puzzle)
        val premise = DeductionPremise.CrossCageSupport(0, 1)
        state.advance(premise.copy(supporting = 0)) shouldBe false
        state.advance(premise.copy(supporting = 99)) shouldBe false
        state.advance(premise) shouldBe true
        state.domain(0) shouldBe setOf(2)
        state.domain(1) shouldBe setOf(1)
        val proof = state.proof()
        val witness = proof.witnesses.single()
        witness.cageAssignments.keys shouldBe setOf(0, 1)
        val forged = witness.copy(cageAssignments = witness.cageAssignments - 1)
        PositiveProofVerifier().replay(puzzle, proof.copy(witnesses = listOf(forged))).status shouldBe DeductionStatus.InvalidProof
        checkPrefix(puzzle, state)
    }

    for (k in 2..3) {
        for (axis in LineAxis.entries) {
            test("fish $k on $axis requires all base positions to fit distinct cover lines") {
                val size = k + 2
                fun cell(base: Int, cover: Int) = if (axis == LineAxis.Row) base * size + cover else cover * size + base
                val puzzle = fixture(size, (0 until k).map { base ->
                    Clue(listOf(cell(base, k), cell(base, k + 1)), ACTION_ADD, size + 2)
                })
                val state = session(puzzle)
                val premise = DeductionPremise.Fish(axis, (0 until k).toList(), 1)
                state.advance(premise) shouldBe false
                for (base in 0 until k) state.advance(DeductionPremise.CageSupport(base)) shouldBe true
                state.advance(premise.copy(baseLines = premise.baseLines.dropLast(1) + k)) shouldBe false
                state.advance(premise) shouldBe true
                (1 in state.domain(cell(k, 0))) shouldBe false
                (1 in state.domain(cell(k, k))) shouldBe true
                checkPrefix(puzzle, state)
            }
        }
    }

    test("replay rejects stale candidates, fabricated changes, wrong dependencies and mismatched puzzles") {
        val puzzle = fixture(3, listOf(Clue(listOf(0, 1), ACTION_ADD, 3)))
        val state = session(puzzle)
        state.advance(DeductionPremise.CageSupport(0)) shouldBe true
        state.advance(DeductionPremise.LineSingle(row0, 3)) shouldBe true
        val proof = state.proof()
        val verifier = PositiveProofVerifier()
        val restored = Json.decodeFromString<DeductionProof>(Json.encodeToString(proof))
        restored shouldBe proof
        verifier.replay(puzzle, restored).status shouldBe DeductionStatus.VerifiedPrefix
        verifier.replay(puzzle, proof.copy(witnesses = proof.witnesses.reversed())).verifiedSteps shouldBe 0
        verifier.replay(fixture(3, emptyList()), proof).status shouldBe DeductionStatus.InvalidProof
        val first = proof.witnesses.first()
        val second = proof.witnesses.last()
        for (forgery in listOf(
            second.copy(strategyId = "NishioWithPairs"),
            second.copy(domainsBefore = second.domainsBefore - 0),
            second.copy(domainsAfter = mapOf(2 to setOf(2))),
            second.copy(placement = Placement(2, 3)),
            second.copy(dependencies = emptySet()),
            second.copy(rows = emptySet()),
        )) {
            val replay = verifier.replay(puzzle, proof.copy(witnesses = listOf(first, forgery)))
            replay.status shouldBe DeductionStatus.InvalidProof
            replay.verifiedSteps shouldBe 1
        }
        val bounded = verifier.replay(puzzle, proof, DeductionLimits(maxSteps = 1))
        bounded.status shouldBe DeductionStatus.Inconclusive
        bounded.verifiedSteps shouldBe 1
        verifier.replay(puzzle, proof).status shouldBe DeductionStatus.VerifiedPrefix
        verifier.replay(puzzle, proof, DeductionLimits(timeoutMillis = 0)).status shouldBe DeductionStatus.Inconclusive
        verifier.replay(puzzle, proof, canceled = { true }).status shouldBe DeductionStatus.Canceled
    }

    test("hidden operator evidence includes alternatives and viable repeated operands in distinct lines") {
        val hidden = fixture(3, listOf(Clue(listOf(0, 1), ACTION_ADD, 2)), shown = false)
        val projected = session(hidden)
        projected.advance(DeductionPremise.CageSupport(0)) shouldBe false
        val negative = DeductionPremise.CageForcesLineDigit(0, row0, 1)
        projected.advance(negative) shouldBe true
        checkPrefix(hidden, projected)

        val diagonal = fixture(3, listOf(Clue(listOf(0, 4), ACTION_ADD, 2)))
        val state = session(diagonal)
        state.advance(DeductionPremise.CageSupport(0)) shouldBe true
        state.domain(0) shouldBe setOf(1)
        state.domain(4) shouldBe setOf(1)
        checkPrefix(diagonal, state)
    }
})

private suspend fun session(puzzle: PublicPuzzle) = ProofSession(puzzle, ProofBudget.start(DeductionLimits()))

private suspend fun checkPrefix(puzzle: PublicPuzzle, state: ProofSession) {
    val proof = state.proof()
    val replay = PositiveProofVerifier().replay(puzzle, proof)
    replay.status shouldBe DeductionStatus.VerifiedPrefix
    replay.verifiedSteps shouldBe proof.witnesses.size
    if (puzzle.width > 4 || puzzle.height > 4) return
    val solutions = enumerateReference(puzzle)
    solutions.isNotEmpty() shouldBe true
    for (step in proof.witnesses) {
        for (solution in solutions) {
            step.domainsAfter.forEach { (cell, allowed) -> (solution[cell] in allowed) shouldBe true }
            step.placement?.let { solution[it.cell] shouldBe it.digit }
        }
    }
}

private data class Clue(val cells: List<Int>, val operator: GridCageAction, val target: Int)

private fun fixture(width: Int, clues: List<Clue>, height: Int = width, shown: Boolean = true): PublicPuzzle {
    val grid = Grid(GameVariant(GridSize(width, height), GameOptionsVariant.createClassic().copy(showOperators = shown)))
    val used = clues.flatMap { it.cells }.toSet()
    val all = clues + grid.cells.indices.filter { it !in used }.map { Clue(listOf(it), ACTION_SINGLE_ALL_POSSIBLES, 0) }
    all.forEachIndexed { id, clue ->
        val cage = GridCage(id, shown, clue.operator, GridCageType.SINGLE)
        cage.result = clue.target
        clue.cells.forEach { cage.addCell(grid.getCell(it)) }
        grid.addCage(cage)
    }
    return checkNotNull(PublicPuzzle.fromGrid(grid))
}

/** Independent small-board reference. No candidate enumeration or proof code is used in its search. */
private fun enumerateReference(puzzle: PublicPuzzle): List<List<Int>> {
    val values = IntArray(puzzle.size)
    val output = mutableListOf<List<Int>>()
    fun visit(index: Int) {
        if (index == values.size) {
            val valid = puzzle.cages.all { cage ->
                val entries = cage.cells.map { values[it] }
                cage.operators.any { op ->
                    when (op) {
                        ACTION_NONE -> entries.single() == cage.target
                        ACTION_SINGLE_ALL_POSSIBLES -> true
                        ACTION_ADD -> entries.sum() == cage.target
                        ACTION_MULTIPLY -> entries.reduce(Int::times) == cage.target
                        ACTION_SUBTRACT -> entries.size == 2 && abs(entries[0] - entries[1]) == cage.target
                        ACTION_DIVIDE -> entries.size == 2 &&
                            entries.max() % entries.min() == 0 && entries.max() / entries.min() == cage.target
                    }
                }
            }
            if (valid) output += values.toList()
            return
        }
        for (digit in puzzle.digits) {
            if ((0 until index).any {
                    values[it] == digit && (it / puzzle.width == index / puzzle.width || it % puzzle.width == index % puzzle.width)
                }
            ) continue
            values[index] = digit
            visit(index + 1)
        }
    }
    visit(0)
    return output
}
