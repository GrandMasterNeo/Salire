package org.piepmeyer.gauguin.ui.main

import android.content.Context
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.widget.Toolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.creation.GridCalculatorFactory
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.difficulty.human.HumanDifficultyCalculatorImpl
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.GameLifecycle
import org.piepmeyer.gauguin.game.RevealCellResult
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.preferences.ApplicationPreferences
import java.lang.ref.WeakReference

class BottomAppBarItemClickListener(
    context: Context,
    private val lifecycleScope: CoroutineScope,
    private val requestNextStep: () -> Unit,
) : Toolbar.OnMenuItemClickListener,
    KoinComponent {
    private val game: Game by inject()
    private val gameLifecycle: GameLifecycle by inject()
    private val preferences: ApplicationPreferences by inject()

    private var diagnosticGeneration: Job? = null

    private val contextWeakReference: WeakReference<Context> = WeakReference(context)

    override fun onMenuItemClick(menuItem: MenuItem): Boolean {
        val context = contextWeakReference.get() ?: return false

        when (menuItem.itemId) {
            R.id.undo -> {
                game.undoOneStep()
            }

            R.id.redo -> {
                game.redoOneStep()
            }

            R.id.eraser -> {
                game.eraseSelectedCell()
            }

            R.id.menu_cancel_generation -> {
                gameLifecycle.cancelNewGame()
            }

            R.id.menu_show_mistakes -> {
                game.markInvalidChoices()
            }

            R.id.menu_reveal_cell -> {
                confirmCellReveal(context)
            }

            R.id.menu_solve_next_step -> {
                requestNextStep()
            }

            R.id.menu_debug_recalculate_difficulty -> {
                recalcuateDifficulty(context)
            }

            R.id.menu_debug_create_unsolved_grid -> {
                createUnsolvedGrid(context)
            }

            R.id.menu_debug_create_nishio_grid -> {
                createNishioGrid(context)
            }
        }

        return true
    }

    private fun confirmCellReveal(context: Context) {
        val currentGrid = game.grid
        val cell = currentGrid.selectedCell ?: return

        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.main_activity_application_bar_item_reveal_cell)
            .setMessage(R.string.main_activity_reveal_cell_confirm)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.main_activity_application_bar_item_reveal_cell) { _, _ ->
                lifecycleScope.launch {
                    if (game.grid === currentGrid && game.revealCell(cell) == RevealCellResult.Unavailable) {
                        Toast.makeText(context, R.string.main_activity_reveal_cell_unavailable, Toast.LENGTH_LONG).show()
                    }
                }
            }.show()
    }

    private fun recalcuateDifficulty(context: Context) {
        val previousDifficulty = game.grid.difficulty.copy()

        game.grid.difficulty = game.grid.difficulty.copy(humanDifficulty = null)
        HumanDifficultyCalculatorImpl(game.grid).ensureDifficultyCalculated()

        val text =
            if (previousDifficulty == game.grid.difficulty) {
                "No changes."
            } else {
                "Previous difficulty ${previousDifficulty.humanDifficultyDisplayable()}, " +
                    "new difficulty ${game.grid.difficulty.humanDifficultyDisplayable()}."
            }

        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }

    private fun createUnsolvedGrid(context: Context) {
        generateDiagnosticGrid(context, "unsolved") { it.difficulty.solvedViaHumanDifficulty == true }
    }

    private fun createNishioGrid(context: Context) {
        generateDiagnosticGrid(context, "Nishio") {
            it.difficulty.solvedViaHumanDifficulty == false || it.difficulty.solvedViaHumanDifficultyIncludingNishio == false
        }
    }

    private fun generateDiagnosticGrid(context: Context, description: String, keepTrying: (Grid) -> Boolean) {
        val source = game.grid
        val request = GridGenerationRequest(source.variant, preferences.mergingCageAlgorithm)
        diagnosticGeneration?.cancel()
        diagnosticGeneration = lifecycleScope.launch {
            var tries = 0
            val diagnostic = withContext(Dispatchers.Default) {
                var candidate: Grid
                do {
                    candidate = GridCalculatorFactory().createCalculator(request).calculate()
                    HumanDifficultyCalculatorImpl(candidate).ensureDifficultyCalculated()
                    tries++
                } while (keepTrying(candidate))
                candidate
            }
            if (game.grid !== source) return@launch
            gameLifecycle.startNewGame(diagnostic)
            Toast.makeText(context, "Calculated $description grid after $tries grid(s).", Toast.LENGTH_LONG).show()
        }
    }
}
