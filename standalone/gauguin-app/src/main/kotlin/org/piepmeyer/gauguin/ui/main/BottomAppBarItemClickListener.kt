package org.piepmeyer.gauguin.ui.main

import android.content.Context
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.widget.Toolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.GameLifecycle
import org.piepmeyer.gauguin.game.RevealCellResult
import java.lang.ref.WeakReference

class BottomAppBarItemClickListener(
    context: Context,
    private val lifecycleScope: CoroutineScope,
    private val requestNextStep: () -> Unit,
    private val checkProgress: () -> Unit,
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

            R.id.menu_check_progress -> checkProgress()

            R.id.menu_reveal_cell -> {
                confirmCellReveal(context)
            }

            R.id.menu_solve_next_step -> {
                requestNextStep()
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
}
