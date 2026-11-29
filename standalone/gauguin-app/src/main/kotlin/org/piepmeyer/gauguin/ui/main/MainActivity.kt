package org.piepmeyer.gauguin.ui.main

import android.app.ActivityOptions
import android.content.Intent
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import android.content.res.Configuration
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import com.google.android.material.snackbar.Snackbar
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.piepmeyer.gauguin.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.piepmeyer.gauguin.calculation.GridCalculationState
import org.piepmeyer.gauguin.databinding.ActivityMainBinding
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.GameLifecycle
import org.piepmeyer.gauguin.options.NumeralSystem
import org.piepmeyer.gauguin.preferences.ApplicationPreferences
import org.piepmeyer.gauguin.ui.ActivityUtils
import org.piepmeyer.gauguin.ui.MainDialogs
import org.piepmeyer.gauguin.ui.difficulty.difficultyLabel
import org.piepmeyer.gauguin.ui.fitSystemInsets
import org.piepmeyer.gauguin.ui.newgame.NewGameActivity

private val logger = KotlinLogging.logger {}

class MainActivity : AppCompatActivity() {
    private val game: Game by inject()
    private val gameLifecycle: GameLifecycle by inject()
    private val applicationPreferences: ApplicationPreferences by inject()
    private val activityUtils: ActivityUtils by inject()
    private val viewModel: MainViewModel by inject()

    private lateinit var binding: ActivityMainBinding
    private lateinit var bottomAppBarService: MainBottomAppBarService
    private val nextStepDialog by lazy { SolveNextStepDialog(this, game) { viewModel.gameStateWithGrid.value.state == GameState.PLAYING } }

    internal fun requestNextStep() = nextStepDialog.request()

    private var keepScreenOn: Boolean = false
    private var generationUnavailableDialog: androidx.appcompat.app.AlertDialog? = null

    public override fun onCreate(savedInstanceState: Bundle?) {
        logger.debug { "Creating activity..." }

        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        activityUtils.configureTheme(this)

        binding = ActivityMainBinding.inflate(layoutInflater)

        configureActivity()

        setContentView(binding.root)
        activityUtils.configureRootView(binding.root)

        PreferenceManager.setDefaultValues(this, R.xml.root_preferences, false)

        game.gridUI = binding.gridview
        binding.gridview.setOnLongClickListener {
            if (binding.gridview.cellLastTouched == null) {
                return@setOnLongClickListener false
            }

            return@setOnLongClickListener game.longClickOnSelectedCell()
        }
        binding.gridview.setOnKeyListener(GridUIOnKeyListener(this))

        if (resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT) binding.gridview.boardVerticalBias = 0.72f
        binding.gridview.grid = game.grid

        supportFragmentManager.commit {
            replace(R.id.keypadFrame, KeyPadFragment())
            replace(R.id.fastFinishingModeFrame, FastFinishingModeFragment())
            replace(R.id.gameSolvedFrame, GameSolvedFragment())
            replace(R.id.gameTopFrame, GameTopFragment())
        }

        registerForContextMenu(binding.gridview)

        bottomAppBarService = MainBottomAppBarService(this, binding)
        bottomAppBarService.initialize()

        val navigationViewService = MainNavigationViewService(this, binding)
        navigationViewService.initialize()


        val preferenceListener =
            OnSharedPreferenceChangeListener { _: SharedPreferences, key: String? ->
                if (key == "theme" || key == "maximumCellSize" || key == "useBroaderCageFrames") {
                    this.recreate()
                }
            }

        val preferences = PreferenceManager.getDefaultSharedPreferences(this.applicationContext)
        preferences.registerOnSharedPreferenceChangeListener(preferenceListener)

        binding.root.fitSystemInsets()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.gameStateWithGrid.collect {
                    reactOnGameState(it.state)
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.nextGridState
                    .combine(viewModel.gameStateWithGrid) { nextGridState, mainUiState ->
                        Pair(nextGridState, mainUiState.state)
                    }.collect {
                        reactOnNextGridState(it)
                    }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.keepScreenOnState.collect {
                    keepScreenOn = it

                    activityUtils.configureKeepScreenOn(this@MainActivity, keepScreenOn)
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.currentGridState.collect { state ->
                    if (state == GridCalculationState.UNAVAILABLE) {
                        showGenerationUnavailable()
                    } else {
                        generationUnavailableDialog?.dismiss()
                        generationUnavailableDialog = null
                    }
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                gameLifecycle.deliveredPuzzleId.collect { puzzleId ->
                    if (puzzleId != null && game.grid.puzzleId == puzzleId) {
                        Snackbar.make(binding.root, R.string.generation_new_puzzle_opened, Snackbar.LENGTH_SHORT)
                            .setAnchorView(binding.mainBottomAppBar)
                            .show()
                        gameLifecycle.acknowledgeDelivery(puzzleId)
                    }
                }
            }
        }

        resources.configuration.apply {
            logger.debug {
                "MainActivity configuration change," +
                    " size ${this.screenWidthDp}x${this.screenHeightDp}," +
                    " dpi ${this.densityDpi}," +
                    " orientation ${this.orientation}," +
                    " screen layout ${this.screenLayout}"
            }
        }

        if (game.grid.cages.isEmpty()) {
            if (savedInstanceState == null) showNewGameDialog()
        } else {
            MainDialogs(this).openNewUserHelpDialog()
        }

        logger.debug { "Finished creating activity." }
    }

    private fun showGenerationUnavailable() {
        if (generationUnavailableDialog?.isShowing == true) return
        val previousGame = game.grid.cages.isNotEmpty()
        val explanation = getString(
            if (previousGame) R.string.generation_previous_game_retained else R.string.generation_no_game_started,
        )
        val request = generationLabel()
        generationUnavailableDialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.generation_unavailable_title)
            .setMessage(listOfNotNull(request, explanation).joinToString("\n\n"))
            .setNegativeButton(android.R.string.cancel) { _, _ -> gameLifecycle.cancelNewGame() }
            .setPositiveButton(R.string.generation_retry) { _, _ -> gameLifecycle.retryNewGame() }
            .setOnCancelListener { gameLifecycle.cancelNewGame() }
            .show()
    }

    private fun generationLabel(): String? {
        val variant = gameLifecycle.requestedGeneration?.variant ?: return null
        val difficulty = variant.options.difficultiesSetting.singleOrNull() ?: return null
        return getString(R.string.puzzle_size_and_difficulty, variant.width, variant.height, getString(difficulty.difficultyLabel()))
    }

    override fun onDestroy() {
        generationUnavailableDialog?.dismiss()
        super.onDestroy()
    }

    private fun reactOnGameState(state: GameState) {
        logger.debug { "game state: $state" }

        runOnUiThread {
            if (state != GameState.PLAYING) nextStepDialog.close(R.string.next_step_state_changed)
            bottomAppBarService.updateAppBarState(state)

            val generating = state == GameState.CALCULATING_NEW_GRID
            binding.gridview.visibility = if (generating || state == GameState.NO_GAME) View.INVISIBLE else View.VISIBLE
            binding.loadingState.visibility = if (generating) View.VISIBLE else View.INVISIBLE
            binding.loadingLabel.text = generationLabel()?.let { getString(R.string.generating_selected_puzzle, it) }
                ?: getString(R.string.generating_puzzle)
            val solved = state == GameState.SOLVED || state == GameState.ALREADY_SOLVED
            binding.keypadFrame.visibility = when {
                state == GameState.PLAYING -> View.VISIBLE
                generating -> View.INVISIBLE
                else -> View.GONE
            }
            binding.fastFinishingModeFrame.visibility = if (state == GameState.PLAYING) View.VISIBLE else View.GONE
            binding.gameSolvedFrame.visibility = if (solved) View.VISIBLE else View.GONE

            when (state) {
                GameState.NO_GAME, GameState.CALCULATING_NEW_GRID -> Unit

                GameState.PLAYING -> {

                    if (applicationPreferences.stopConfettiImmediatelyWhenStartingNewGame) {
                        binding.konfettiView.reset()
                    } else {
                        binding.konfettiView.stopGracefully()
                    }

                    updateNumeralSystemIcon()

                    binding.gridview.reCreate()
                    binding.gridview.invalidate()
                }

                GameState.ALREADY_SOLVED -> {}

                GameState.SOLVED -> {
                    KonfettiStarter(binding.konfettiView).startKonfetti()
                }
            }
        }
    }

    private fun reactOnNextGridState(statePair: Pair<GridCalculationState, GameState>) {
        runOnUiThread {
            binding.pendingNextGridCalculation.visibility =
                when {
                    statePair.second in listOf(GameState.SOLVED, GameState.ALREADY_SOLVED) -> View.INVISIBLE
                    statePair.first == GridCalculationState.CURRENTLY_CALCULATING -> View.VISIBLE
                    else -> View.INVISIBLE
                }
        }
    }

    public override fun onPause() {
        logger.debug { "Pausing main activity..." }
        gameLifecycle.pauseGame()

        super.onPause()
        logger.debug { "Main activity paused." }
    }

    override fun onStop() {
        logger.debug { "Stopping main activity..." }
        nextStepDialog.close()
        gameLifecycle.saveCurrentGame()

        super.onStop()
        logger.debug { "Main activity stopped." }
    }

    public override fun onResume() {
        configureActivity()

        binding.konfettiView.reset()

        if (game.grid.isActive) {
            binding.gridview.requestFocus()
            binding.gridview.invalidate()
            gameLifecycle.resumeGame()
        }

        super.onResume()
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_BACK && binding.gridview.isSelectorShown) {
            binding.gridview.requestFocus()
            binding.gridview.isSelectorShown = false
            binding.gridview.invalidate()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun configureActivity() {
        activityUtils.configureMainContainerBackground(binding.container)
        activityUtils.configureKeepScreenOn(this, keepScreenOn)
        activityUtils.configureFullscreen(this)

        binding.gridview.updateTheme(activityUtils)
    }

    fun showNewGameDialog() {
        val intent = Intent(this, NewGameActivity::class.java)
        if (game.grid.cages.isEmpty()) {
            startActivity(intent)
            return
        }

        val options =
            ActivityOptions.makeSceneTransitionAnimation(
                this,
                game.gridUI as View,
                "grid",
            )

        startActivity(intent, options.toBundle())
    }

    private fun updateNumeralSystemIcon() {
        if (game.grid.variant.options.numeralSystem == NumeralSystem.Decimal) {
            binding.numeralSystem.visibility = View.INVISIBLE
        } else {
            binding.numeralSystem.visibility = View.VISIBLE
            binding.numeralSystem.setImageResource(
                when (game.grid.variant.options.numeralSystem) {
                    NumeralSystem.Binary -> R.drawable.numeric_2_box_outline
                    NumeralSystem.Quaternary -> R.drawable.numeric_4_box_outline
                    NumeralSystem.Octal -> R.drawable.numeric_8_box_outline
                    NumeralSystem.DuoDecimal -> R.drawable.alpha_b_box_outline
                    NumeralSystem.Hexadecimal -> R.drawable.alpha_f_box_outline
                    NumeralSystem.Decimal -> R.drawable.baseline_pending_20
                },
            )
        }
    }

    fun checkProgress() {
        if (viewModel.gameStateWithGrid.value.state == GameState.PLAYING) {
            BalloonHintPopup(binding, resources, game, baseContext, theme, this).show()
        }
    }

    fun gameSaved() {
        Snackbar
            .make(
                binding.root,
                resources.getText(R.string.main_activity_application_bar_item_current_game_saved),
                Snackbar.LENGTH_LONG,
            ).show()
    }
}
