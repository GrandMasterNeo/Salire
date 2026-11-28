package org.piepmeyer.gauguin.ui.main

import android.content.Context
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.widget.Toolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.creation.GridCalculatorFactory
import org.piepmeyer.gauguin.difficulty.human.HumanDifficultyCalculatorImpl
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.GameLifecycle
import org.piepmeyer.gauguin.grid.Grid
import java.lang.ref.WeakReference

class BottomAppBarItemClickListener(
    context: Context,
    private val viewModel: MainViewModel,
) : Toolbar.OnMenuItemClickListener,
    KoinComponent {
    private val game: Game by inject()
    private val gameLifecycle: GameLifecycle by inject()

    private val contextWeakReference: WeakReference<Context> = WeakReference(context)

    override fun onMenuItemClick(menuItem: MenuItem): Boolean {
        val context = contextWeakReference.get() ?: return false

        when (menuItem.itemId) {
            R.id.undo -> {
                game.undoOneStep()
            }

            R.id.eraser -> {
                game.eraseSelectedCell()
            }

            R.id.menu_show_mistakes -> {
                game.markInvalidChoices()
            }

            R.id.menu_reveal_cell -> {
                confirmCellReveal(context)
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
                if (game.grid === currentGrid && currentGrid.selectedCell === cell) {
                    game.revealCell(cell)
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
        viewModel.applicationScope.launch(Dispatchers.Default) {
            var grid: Grid?
            var tries = 0

            do {
                grid = GridCalculatorFactory().createCalculator(game.grid.variant).calculate()
                HumanDifficultyCalculatorImpl(grid).ensureDifficultyCalculated()
                tries++
            } while (grid.difficulty.solvedViaHumanDifficulty == true)

            gameLifecycle.startNewGame(grid)

            launch(Dispatchers.Main) {
                Toast
                    .makeText(
                        context,
                        "Calculated unsolved grid after $tries grid(s) at all.",
                        Toast.LENGTH_LONG,
                    ).show()
            }
        }
    }

    private fun createNishioGrid(context: Context) {
        viewModel.applicationScope.launch(Dispatchers.Default) {
            var grid: Grid?
            var tries = 0

            do {
                grid = GridCalculatorFactory().createCalculator(game.grid.variant).calculate()
                HumanDifficultyCalculatorImpl(grid).ensureDifficultyCalculated()
                tries++
            } while (grid.difficulty.solvedViaHumanDifficulty == false || grid.difficulty.solvedViaHumanDifficultyIncludingNishio == false)

            gameLifecycle.startNewGame(grid)

            launch(Dispatchers.Main) {
                Toast
                    .makeText(
                        context,
                        "Calculated nishio grid after $tries grid(s) at all.",
                        Toast.LENGTH_LONG,
                    ).show()
            }
        }
    }
}
