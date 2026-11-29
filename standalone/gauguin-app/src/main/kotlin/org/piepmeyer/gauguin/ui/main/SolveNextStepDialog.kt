package org.piepmeyer.gauguin.ui.main

import android.content.DialogInterface
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.difficulty.human.proof.NextStepOutcome
import org.piepmeyer.gauguin.difficulty.human.proof.NextStepPreview
import org.piepmeyer.gauguin.difficulty.human.proof.NextStepResult
import org.piepmeyer.gauguin.difficulty.human.proof.NextStepSession
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.math.proof.DeductionStatus

internal class SolveNextStepDialog(
    private val activity: MainActivity,
    private val game: Game,
    private val isPlaying: () -> Boolean,
) {
    private val session = NextStepSession(game)
    private var dialog: AlertDialog? = null
    private var search: Job? = null
    private var watchBoard: Job? = null

    fun request() {
        if (dialog != null || !canUseBoard()) return
        val revision = game.deductionRevision.value
        dialog = builder()
            .setMessage(R.string.next_step_checking)
            .setNegativeButton(android.R.string.cancel) { _, _ -> close(R.string.next_step_canceled) }
            .setOnCancelListener { close(R.string.next_step_canceled) }
            .showStep()

        watchBoard = activity.lifecycleScope.launch {
            game.deductionRevision.first { it != revision }
            close(R.string.next_step_state_changed)
        }
        search = activity.lifecycleScope.launch {
            val result = session.request(revision)
            if (!canUseBoard() || game.deductionRevision.value != revision) {
                close(R.string.next_step_state_changed)
            } else {
                when (result) {
                    is NextStepPreview.Ready -> showGuidance(result, reasoning = false)
                    is NextStepPreview.Unavailable -> close(message(result.result))
                    NextStepPreview.StateChanged -> close(R.string.next_step_state_changed)
                }
            }
        }
    }

    private fun canUseBoard() = activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) && isPlaying()

    private fun showGuidance(preview: NextStepPreview.Ready, reasoning: Boolean) {
        val title = if (reasoning) R.string.next_step_reasoning_title else R.string.next_step_guidance_title
        val action = if (reasoning) R.string.next_step_show_outcome else R.string.next_step_show_reasoning
        replaceDialog(title, formatGuidance(activity, preview, reasoning))
            .setPositiveButton(action) { _, _ ->
                if (!canUseBoard()) {
                    close(R.string.next_step_state_changed)
                } else if (reasoning) {
                    val outcome = session.revealOutcome(preview)
                    if (outcome != null) showOutcomeDialog(outcome) else close(R.string.next_step_state_changed)
                } else if (session.explain(preview)) {
                    showGuidance(preview, reasoning = true)
                } else {
                    close(R.string.next_step_state_changed)
                }
            }.showStep().also { dialog = it }
    }

    private fun replaceDialog(title: Int, message: String): MaterialAlertDialogBuilder {
        dialog?.dismiss()
        return builder()
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(R.string.next_step_decline) { _, _ -> close(R.string.next_step_declined) }
            .setOnCancelListener { close(R.string.next_step_declined) }
    }

    private fun showOutcomeDialog(outcome: NextStepOutcome) {
        dialog = replaceDialog(R.string.next_step_outcome_title, formatNextStep(activity, outcome))
            .setPositiveButton(R.string.next_step_apply) { _, _ ->
                watchBoard?.cancel()
                dialog?.dismiss()
                dialog = null
                val applied = canUseBoard() && session.authorize(outcome)
                close()
                showOutcome(if (applied) R.string.next_step_applied else R.string.next_step_state_changed)
            }
            .showStep()
    }

    private fun builder() = MaterialAlertDialogBuilder(activity)
        .setTitle(R.string.main_activity_application_bar_item_solve_next_step)

    private fun MaterialAlertDialogBuilder.showStep(): AlertDialog = show().apply {
        val density = activity.resources.displayMetrics.density
        val maxWidth = (560 * density).toInt()
        val viewport = activity.findViewById<ViewGroup>(R.id.mainConstraintLayout)
        if (viewport.width > maxWidth) window?.setLayout(maxWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
        for (action in listOf(DialogInterface.BUTTON_POSITIVE, DialogInterface.BUTTON_NEGATIVE)) {
            getButton(action)?.apply {
                setSingleLine(false)
                minHeight = (48 * density).toInt()
            }
        }
    }

    fun close(message: Int? = null) {
        val wasOpen = dialog != null
        search?.cancel()
        search = null
        watchBoard?.cancel()
        watchBoard = null
        session.cancel()
        dialog?.dismiss()
        dialog = null
        if (wasOpen && message != null) showOutcome(message)
    }

    private fun showOutcome(message: Int) = Toast.makeText(activity, message, Toast.LENGTH_LONG).show()

    private fun message(result: NextStepResult.Unavailable) = when {
        result.limitReached -> R.string.next_step_limit
        result.status == DeductionStatus.Stalled -> R.string.next_step_stalled
        result.status == DeductionStatus.Contradictory -> R.string.next_step_contradiction
        result.status == DeductionStatus.Canceled -> R.string.next_step_canceled
        else -> R.string.next_step_unavailable
    }
}
