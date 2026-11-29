package org.piepmeyer.gauguin.difficulty.human.proof

import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.proof.DeductionInterrupted
import org.piepmeyer.gauguin.math.proof.DeductionLimits
import org.piepmeyer.gauguin.math.proof.DeductionPremise
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import org.piepmeyer.gauguin.math.proof.DeductionWitness
import org.piepmeyer.gauguin.math.proof.PositiveProofVerifier
import org.piepmeyer.gauguin.math.proof.ProofBudget
import org.piepmeyer.gauguin.math.proof.ProofSession
import org.piepmeyer.gauguin.math.proof.TotalRelation
import org.piepmeyer.gauguin.math.proof.proofIdentity
import java.util.Collections

/** The caller supplies a board identity and advances its revision whenever player state changes. */
data class PlayerDeductionState(
    val puzzleId: String,
    val revision: Long,
    val entries: List<Int?>,
    val pencilMarks: List<Set<Int>>,
)

sealed interface NextStepEffect {
    val cell: Int

    data class Place(override val cell: Int, val digit: Int) : NextStepEffect

    /** Digits excluded mathematically. Only intersect these with the player's existing notes, if authorized. */
    data class Exclude(override val cell: Int, val digits: Set<Int>) : NextStepEffect
}

sealed interface NextStepResult {
    data class Ready(val deduction: ProposedDeduction) : NextStepResult
    data class Unavailable(val status: DeductionStatus, val reason: String, val limitReached: Boolean = false) : NextStepResult
}

class ProposedDeduction internal constructor(
    val strategyId: String,
    val premise: DeductionPremise,
    val premiseDomains: Map<Int, Set<Int>>,
    val relevantCages: Set<Int>,
    val assumedEntries: Map<Int, Int>,
    val justification: String,
    val effect: NextStepEffect,
    private val puzzleHash: String,
    private val state: PlayerDeductionState,
) {
    val relevantCells: Set<Int> get() = premiseDomains.keys

    /** The application must call this again at authorization time. This API never applies the effect. */
    fun isCurrent(puzzle: PublicPuzzle, player: PlayerDeductionState): Boolean =
        puzzle.proofIdentity() == puzzleHash && player == state
}

/** Educational preview conditional on the supplied entries. Pencil marks are never mathematical premises. */
class SolveNextStep {
    suspend fun propose(
        puzzle: PublicPuzzle,
        player: PlayerDeductionState,
        limits: DeductionLimits = DeductionLimits(),
        canceled: () -> Boolean = { false },
    ): NextStepResult {
        val snapshot = player.copy(entries = player.entries.toList(), pencilMarks = player.pencilMarks.map { it.toSet() })
        val budget = ProofBudget.start(limits, canceled)
        return try {
            budget.check()
            if (snapshot.pencilMarks.size != puzzle.size || snapshot.puzzleId.isBlank() || snapshot.revision < 0) {
                return NextStepResult.Unavailable(DeductionStatus.Inconclusive, "Player snapshot has an invalid shape or revision")
            }
            val session = ProofSession.forPlayer(puzzle, budget, snapshot.entries)
            session.checkConsistency()
            val search = PremiseSearch(session, budget, DeductionTraversal.Forward) { offeredEffect(it, snapshot) != null }
            if (snapshot.entries.none { it == null } || !search.advance()) {
                return NextStepResult.Unavailable(DeductionStatus.Stalled, "No actionable single deduction was found under the supplied entries")
            }

            val witness = session.proof().witnesses.single()
            val replay = PositiveProofVerifier().verifyPlayerStep(puzzle, snapshot.entries, witness, limits, canceled)
            if (replay.status != DeductionStatus.VerifiedPrefix) {
                return NextStepResult.Unavailable(replay.status, replay.detail ?: "The deduction could not be replayed", replay.limitReached)
            }
            val effect = checkNotNull(offeredEffect(witness, snapshot))
            val assumptions = snapshot.entries.mapIndexedNotNull { cell, entry ->
                entry?.let { cell to it }
            }.toMap()
            NextStepResult.Ready(
                ProposedDeduction(
                    witness.strategyId, witness.premise, witness.domainsBefore, witness.cageAssignments.keys,
                    Collections.unmodifiableMap(assumptions), reasoning(witness.premise),
                    effect, puzzle.proofIdentity(), snapshot,
                ),
            )
        } catch (interrupted: DeductionInterrupted) {
            NextStepResult.Unavailable(interrupted.status, interrupted.message ?: "Deduction interrupted", interrupted.limitReached)
        }
    }

    private fun offeredEffect(witness: DeductionWitness, player: PlayerDeductionState): NextStepEffect? {
        witness.placement?.let { return NextStepEffect.Place(it.cell, it.digit) }
        val changes = witness.domainsAfter.entries.sortedBy { it.key }
        for ((cell, after) in changes) {
            val digit = after.singleOrNull()
            if (digit != null) return NextStepEffect.Place(cell, digit)
        }
        for ((cell, after) in changes) {
            val excluded = player.pencilMarks[cell].intersect(witness.domainsBefore.getValue(cell) - after)
            excluded.minOrNull()?.let { return NextStepEffect.Exclude(cell, setOf(it)) }
        }
        return null
    }

    private fun reasoning(premise: DeductionPremise): String = when (premise) {
        is DeductionPremise.Singleton -> "Only one digit remains for the selected cell."
        is DeductionPremise.FixedPeer -> "A digit already assigned in a row or column cannot also appear in another cell in that line."
        is DeductionPremise.CageSupport -> "Only digits supported by a feasible arithmetic assignment can appear at this cage position."
        is DeductionPremise.LineSingle -> "The required digit has only one supported position in this line."
        is DeductionPremise.NakedSubset -> "These cells must occupy every digit in their shared domain."
        is DeductionPremise.HiddenSubset -> "These required digits can occur only in their reserved cells."
        is DeductionPremise.CageForcesLineDigit -> "Every feasible cage assignment uses the digit in this line segment."
        is DeductionPremise.LineForcesCageDigit -> "Every position for the required digit is in this cage."
        is DeductionPremise.CrossCageSupport -> "The excluded digits have no jointly compatible positional support in these cages."
        is DeductionPremise.Fish -> "The base lines use every available occurrence of the digit in the cover lines."
        is DeductionPremise.AllDifferent -> "The excluded digits cannot participate in a distinct assignment for the line."
        is DeductionPremise.CageJoin -> "No simultaneous assignment of the joined cages supports the excluded digits."
        is DeductionPremise.LineTotal -> when (premise.relation) {
            TotalRelation.Exact -> "The excluded digits cannot make the required total with the other cage projections."
            TotalRelation.Parity -> "The excluded digits cannot match the required parity with the other cage projections."
            TotalRelation.Interval -> "The excluded digits leave a total outside the attainable bounds of the other cage projections."
        }
        is DeductionPremise.Wing -> "Either choice in the pivot forces a wing to use the digit seen by this cell."
        is DeductionPremise.CageComplement -> "The two cage positions always use opposite members of the same pair."
        is DeductionPremise.CellCagePair -> "The bivalue cell and cage intersection together consume both digits."
    }
}
