package org.piepmeyer.gauguin.ui.main

import android.view.MenuItem
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.databinding.ActivityMainBinding
import org.piepmeyer.gauguin.game.Game

class MainBottomAppBarService(
    private val mainActivity: MainActivity,
    private val binding: ActivityMainBinding,
) : KoinComponent {
    private val game: Game by inject()

    private var undoButton: View? = null
    private var undoMenuItem: MenuItem? = null
    private var redoMenuItem: MenuItem? = null

    private var eraserButton: View? = null
    private var eraserMenuItem: MenuItem? = null
    private var state = GameState.CALCULATING_NEW_GRID

    fun initialize() {
        undoButton = mainActivity.findViewById(R.id.undo)

        /*
         * Depending on the available size, the app bar decides to create the eraser either as a
         * button or a menu item. So we have to handle both cases.
         */
        eraserButton = mainActivity.findViewById(R.id.eraser)

        val menu = binding.mainBottomAppBar.menu
        eraserMenuItem = menu.findItem(R.id.eraser)
        undoMenuItem = menu.findItem(R.id.undo)
        redoMenuItem = menu.findItem(R.id.redo)
        mainActivity.lifecycleScope.launch {
            mainActivity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                game.deductionRevision.collect { updateHistory() }
            }
        }

        undoButton?.setOnClickListener { game.undoOneStep() }
        undoMenuItem?.setOnMenuItemClickListener {
            game.undoOneStep()

            true
        }

        eraserButton?.setOnClickListener { game.eraseSelectedCell() }
        eraserMenuItem?.setOnMenuItemClickListener {
            game.eraseSelectedCell()

            true
        }
    }

    fun updateAppBarState(state: GameState) {
        this.state = state
        val playing = state == GameState.PLAYING
        eraserButton?.isEnabled = playing
        eraserMenuItem?.isVisible = playing
        val menu = binding.mainBottomAppBar.menu
        menu.findItem(R.id.menu_check_progress).isVisible = playing
        menu.findItem(R.id.menu_reveal_cell).isVisible = playing
        menu.findItem(R.id.menu_show_mistakes).isVisible = playing
        menu.findItem(R.id.menu_solve_next_step).isVisible = playing
        menu.findItem(R.id.menu_cancel_generation).isVisible = state == GameState.CALCULATING_NEW_GRID
        updateHistory()
    }

    private fun updateHistory() {
        val playing = state == GameState.PLAYING
        val canUndo = state != GameState.CALCULATING_NEW_GRID && game.canUndo()
        undoButton?.isEnabled = canUndo
        undoMenuItem?.isEnabled = canUndo
        undoMenuItem?.isVisible = playing || canUndo
        val canRedo = state != GameState.CALCULATING_NEW_GRID && game.undoManager.redoPossible()
        redoMenuItem?.isVisible = playing || canRedo
        redoMenuItem?.isEnabled = canRedo
    }
}
