package org.piepmeyer.gauguin.difficulty.human.proof

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.proof.DeductionLimits
import org.piepmeyer.gauguin.math.proof.DeductionProfile
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import org.piepmeyer.gauguin.math.proof.PositiveProofVerifier
import org.piepmeyer.gauguin.math.proof.ReferenceDeductionOracle
import org.piepmeyer.gauguin.options.DigitSetting
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant

class SolveNextStepTest : FunSpec({
    test("a next placement is checked from public clues regardless of handwritten candidates") {
        val puzzle = puzzle(3, onlyGiven = 1)
        val entries = MutableList<Int?>(9) { null }
        val pencil = MutableList<Set<Int>>(9) { emptySet() }
        pencil[0] = setOf(2, 3)
        val player = PlayerDeductionState("board", 4, entries, pencil)
        val api = SolveNextStep()

        val proposal = (api.propose(puzzle, player) as NextStepResult.Ready).deduction
        proposal.effect shouldBe NextStepEffect.Place(0, 1)
        proposal.justification.isNotBlank() shouldBe true
        proposal.isCurrent(puzzle, player) shouldBe true
        entries.all { it == null } shouldBe true
        pencil[0] shouldBe setOf(2, 3)

        proposal.isCurrent(puzzle, player.copy(puzzleId = "another-board")) shouldBe false
        proposal.isCurrent(puzzle, player.copy(revision = 5)) shouldBe false
        proposal.isCurrent(puzzle(3, onlyGiven = 2), player) shouldBe false
        entries[8] = 3
        proposal.isCurrent(puzzle, player) shouldBe false
        entries[8] = null
        pencil[7] = setOf(1)
        proposal.isCurrent(puzzle, player) shouldBe false

        val noMarks = PlayerDeductionState("board", 5, entries, List(9) { emptySet() })
        val retried = (api.propose(puzzle, noMarks) as NextStepResult.Ready).deduction
        retried.effect shouldBe proposal.effect
    }

    test("a next exclusion names exactly one cell and only proven existing pencil digits") {
        val puzzle = puzzle(4)
        val entries = List<Int?>(16) { if (it == 0) 1 else null }
        val notes = List(16) { when (it) { 1 -> setOf(1, 3); 10 -> setOf(2, 4); else -> emptySet() } }
        val player = PlayerDeductionState("board", 0, entries, notes)
        val api = SolveNextStep()
        val deduction = (api.propose(puzzle, player) as NextStepResult.Ready).deduction
        deduction.effect shouldBe NextStepEffect.Exclude(1, setOf(1))
        deduction.assumedEntries shouldBe mapOf(0 to 1)
        player.pencilMarks[1] shouldBe setOf(1, 3)
        player.pencilMarks[10] shouldBe setOf(2, 4)
        val completions = ReferenceDeductionOracle(puzzle).completeSolutions(entries)
        completions.isNotEmpty() shouldBe true
        completions.all { it[1] != 1 } shouldBe true

        val revised = player.copy(revision = 1, pencilMarks = notes.mapIndexed { i, values -> if (i == 1) values - 1 else values })
        deduction.isCurrent(puzzle, revised) shouldBe false
        (api.propose(puzzle, revised) as NextStepResult.Unavailable).status shouldBe DeductionStatus.Stalled
    }

    test("next step separates contradictions, stalls and bounded outcomes without correcting entries") {
        val puzzle = puzzle(3, onlyGiven = 1)
        val entries = List<Int?>(9) { if (it == 0) 2 else null }
        val player = PlayerDeductionState("board", 0, entries, List(9) { emptySet() })
        val api = SolveNextStep()
        (api.propose(puzzle, player) as NextStepResult.Unavailable).status shouldBe DeductionStatus.Contradictory
        player.entries[0] shouldBe 2
        (api.propose(puzzle, player, DeductionLimits(maxWork = 0)) as NextStepResult.Unavailable).status shouldBe
            DeductionStatus.Inconclusive
        (api.propose(puzzle, player, canceled = { true }) as NextStepResult.Unavailable).status shouldBe DeductionStatus.Canceled
        val blank = player.copy(entries = List(9) { null })
        (api.propose(puzzle(3), blank) as NextStepResult.Unavailable).status shouldBe DeductionStatus.Stalled
    }

    test("both schedules produce deterministic replayable zero-origin proofs with separate request state") {
        val puzzle = puzzle(3, zero = true, allGivens = true)
        val solver = PositiveDeductionSolver()
        val verifier = PositiveProofVerifier()
        solver.solve(puzzle).status shouldBe DeductionStatus.Inconclusive
        val limits = DeductionLimits(profile = DeductionProfile.LegacyZeroOrigin)
        val forward = solver.solve(puzzle, limits, DeductionTraversal.Forward)
        val reverse = solver.solve(puzzle, limits, DeductionTraversal.Reverse)
        forward.status shouldBe DeductionStatus.Deduced
        reverse.status shouldBe DeductionStatus.Deduced
        val a = checkNotNull(forward.proof)
        val b = checkNotNull(reverse.proof)
        (a != b) shouldBe true
        solver.solve(puzzle, limits, DeductionTraversal.Reverse).proof shouldBe b
        for (proof in listOf(a, b)) {
            verifier.replay(puzzle, proof, limits).status shouldBe DeductionStatus.Deduced
            ReferenceDeductionOracle(puzzle).audit(proof) shouldBe 1
        }
        checkNotNull(forward.metrics).initialProjectedCandidates shouldBe 9
    }
})

private fun puzzle(size: Int, onlyGiven: Int? = null, zero: Boolean = false, allGivens: Boolean = false): PublicPuzzle {
    val digits = if (zero) DigitSetting.FIRST_DIGIT_ZERO else DigitSetting.FIRST_DIGIT_ONE
    val grid = Grid(GameVariant(GridSize(size, size), GameOptionsVariant.createClassic(digits)))
    grid.cells.forEach { cell ->
        val fixed = allGivens || cell.cellNumber == 0 && onlyGiven != null
        val action = if (fixed) GridCageAction.ACTION_NONE else GridCageAction.ACTION_SINGLE_ALL_POSSIBLES
        val cage = GridCage(cell.cellNumber, true, action, GridCageType.SINGLE)
        cage.result = if (allGivens) (cell.row + cell.column) % size else onlyGiven ?: 0
        cage.addCell(cell)
        grid.addCage(cage)
    }
    return checkNotNull(PublicPuzzle.fromGrid(grid))
}
