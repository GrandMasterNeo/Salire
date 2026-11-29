package org.piepmeyer.gauguin.difficulty.human.proof

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.piepmeyer.gauguin.game.DeductionBoard
import org.piepmeyer.gauguin.game.DeductionEdit
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.proof.DeductionPremise

sealed interface NextStepPreview {
    class Ready internal constructor(val focus: DeductionFocus, val assumesEntries: Boolean) : NextStepPreview

    data class Unavailable(val result: NextStepResult.Unavailable) : NextStepPreview

    data object StateChanged : NextStepPreview
}

enum class DeductionFocus {
    CellCandidates, LineUniqueness, CageArithmetic, LinePosition, Subset,
    CageAndLine, CrossCage, PositionalMatching, LineTotal, PivotAndWings, PairSupport,
}

class NextStepOutcome internal constructor(val puzzle: PublicPuzzle, val deduction: ProposedDeduction)

/** A verified step is held privately until the player requests its reasoning and then its outcome. */
class NextStepSession internal constructor(
    private val game: Game,
    private val propose: suspend (PublicPuzzle, PlayerDeductionState) -> NextStepResult,
) {
    constructor(game: Game) : this(game, { puzzle, player -> SolveNextStep().propose(puzzle, player) })

    private var request: Job? = null
    private var pending: Pending? = null

    private enum class Stage { Guidance, Reasoning, Outcome }
    private class Pending(val guidance: NextStepPreview.Ready, val outcome: NextStepOutcome, var stage: Stage = Stage.Guidance)

    suspend fun request(expectedRevision: Long): NextStepPreview = coroutineScope {
        val owner = checkNotNull(coroutineContext[Job])
        val board = synchronized(this@NextStepSession) {
            cancel()
            val board = game.deductionBoard()?.takeIf { it.revision == expectedRevision }
                ?: return@coroutineScope NextStepPreview.StateChanged
            request = owner
            board
        }
        try {
            val result = withContext(Dispatchers.Default) { propose(board.puzzle, board.playerState()) }
            synchronized(this@NextStepSession) {
                ensureActive()
                if (request !== owner || game.deductionRevision.value != board.revision) {
                    return@synchronized NextStepPreview.StateChanged
                }
                when (result) {
                    is NextStepResult.Ready -> {
                        val current = game.deductionBoard()
                        if (current == null || !result.deduction.isCurrent(current.puzzle, current.playerState())) {
                            NextStepPreview.StateChanged
                        } else {
                            val guidance = NextStepPreview.Ready(
                                result.deduction.premise.focus(),
                                result.deduction.assumedEntries.isNotEmpty(),
                            )
                            pending = Pending(guidance, NextStepOutcome(board.puzzle, result.deduction))
                            guidance
                        }
                    }
                    is NextStepResult.Unavailable -> NextStepPreview.Unavailable(result)
                }
            }
        } finally {
            synchronized(this@NextStepSession) {
                if (request === owner) request = null
            }
        }
    }

    @Synchronized
    fun explain(offered: NextStepPreview.Ready): Boolean {
        val step = pending?.takeIf { it.guidance === offered && it.stage == Stage.Guidance } ?: return false
        if (!isCurrent(step)) return false
        step.stage = Stage.Reasoning
        return true
    }

    @Synchronized
    fun revealOutcome(offered: NextStepPreview.Ready): NextStepOutcome? {
        val step = pending?.takeIf { it.guidance === offered && it.stage == Stage.Reasoning } ?: return null
        if (!isCurrent(step)) return null
        step.stage = Stage.Outcome
        return step.outcome
    }

    private fun isCurrent(step: Pending): Boolean {
        val board = game.deductionBoard()
        val current = board != null && step.outcome.deduction.isCurrent(board.puzzle, board.playerState())
        if (!current) pending = null
        return current
    }

    @Synchronized
    fun authorize(offered: NextStepOutcome): Boolean {
        val step = pending ?: return false
        if (step.outcome !== offered || step.stage != Stage.Outcome) return false
        pending = null
        val deduction = offered.deduction
        val edit = when (val effect = deduction.effect) {
            is NextStepEffect.Place -> DeductionEdit.Place(effect.cell, effect.digit)
            is NextStepEffect.Exclude -> DeductionEdit.Exclude(effect.cell, effect.digits.single())
        }
        return game.applyDeduction(edit) { live -> deduction.isCurrent(live.puzzle, live.playerState()) }
    }

    @Synchronized
    fun cancel() {
        request?.cancel()
        request = null
        pending = null
    }
}

private fun DeductionBoard.playerState() = PlayerDeductionState(puzzleId, revision, entries, notes)

private fun DeductionPremise.focus(): DeductionFocus = when (this) {
    is DeductionPremise.Singleton -> DeductionFocus.CellCandidates
    is DeductionPremise.FixedPeer, is DeductionPremise.AllDifferent -> DeductionFocus.LineUniqueness
    is DeductionPremise.CageSupport -> DeductionFocus.CageArithmetic
    is DeductionPremise.LineSingle -> DeductionFocus.LinePosition
    is DeductionPremise.NakedSubset, is DeductionPremise.HiddenSubset -> DeductionFocus.Subset
    is DeductionPremise.CageForcesLineDigit, is DeductionPremise.LineForcesCageDigit -> DeductionFocus.CageAndLine
    is DeductionPremise.CrossCageSupport, is DeductionPremise.CageJoin -> DeductionFocus.CrossCage
    is DeductionPremise.Fish -> DeductionFocus.PositionalMatching
    is DeductionPremise.LineTotal -> DeductionFocus.LineTotal
    is DeductionPremise.Wing -> DeductionFocus.PivotAndWings
    is DeductionPremise.CageComplement, is DeductionPremise.CellCagePair -> DeductionFocus.PairSupport
}
