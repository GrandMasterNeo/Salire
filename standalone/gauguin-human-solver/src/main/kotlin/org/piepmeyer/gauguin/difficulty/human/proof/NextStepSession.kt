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

sealed interface NextStepPreview {
    class Ready internal constructor(val puzzle: PublicPuzzle, val deduction: ProposedDeduction) : NextStepPreview

    data class Unavailable(val result: NextStepResult.Unavailable) : NextStepPreview

    data object StateChanged : NextStepPreview
}

/** One request and one authorization per gameplay session. The proof search holds no live board. */
class NextStepSession internal constructor(
    private val game: Game,
    private val propose: suspend (PublicPuzzle, PlayerDeductionState) -> NextStepResult,
) {
    constructor(game: Game) : this(game, { puzzle, player -> SolveNextStep().propose(puzzle, player) })

    private var request: Job? = null
    private var preview: NextStepPreview.Ready? = null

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
                            NextStepPreview.Ready(board.puzzle, result.deduction).also { preview = it }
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
    fun authorize(offered: NextStepPreview.Ready): Boolean {
        if (preview !== offered) return false
        preview = null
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
        preview = null
    }
}

private fun DeductionBoard.playerState() = PlayerDeductionState(puzzleId, revision, entries, notes)
