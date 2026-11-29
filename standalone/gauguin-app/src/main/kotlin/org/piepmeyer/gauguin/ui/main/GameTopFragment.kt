package org.piepmeyer.gauguin.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.Utils
import org.piepmeyer.gauguin.databinding.FragmentMainGameTopBinding
import org.piepmeyer.gauguin.difficulty.GameDifficultyRatingService
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.GameLifecycle
import org.piepmeyer.gauguin.game.PlayTimeListener
import org.piepmeyer.gauguin.preferences.ApplicationPreferences
import org.piepmeyer.gauguin.ui.difficulty.MainGameDifficultyLevelBalloon
import org.piepmeyer.gauguin.ui.difficulty.difficultyLabel

class GameTopFragment :
    Fragment(R.layout.fragment_main_game_top),
    PlayTimeListener,
    KoinComponent {
    private val game: Game by inject()
    private val gameLifecycle: GameLifecycle by inject()
    private val applicationPreferences: ApplicationPreferences by inject()
    private val viewModel: MainViewModel by inject()
    private val difficultyService: GameDifficultyRatingService by inject()

    private lateinit var binding: FragmentMainGameTopBinding

    private val showtimer = applicationPreferences.showTimer()

    override fun onCreateView(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentMainGameTopBinding.inflate(inflater, parent, false)

        val onClickListener =
            View.OnClickListener {
                val difficulty = difficultyService.difficultyOfGrid(game.grid)

                MainGameDifficultyLevelBalloon(difficulty, game.grid.variant).showBalloon(
                    baseView = it,
                    inflater = inflater,
                    parent = parent!!,
                    lifecycleOwner = this,
                    anchorView = it,
                )
            }

        val config = resources.configuration
        if (config.screenWidthDp < 360 || config.fontScale >= 1.5f) {
            binding.appname.visibility = View.GONE
        }

        binding.difficulty.setOnClickListener(onClickListener)

        return binding.root
    }

    override fun onPause() {
        gameLifecycle.removePlayTimeListener(this)

        super.onPause()
    }

    override fun onResume() {
        gameLifecycle.addPlayTimeListener(this)

        super.onResume()
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.gameStateWithGrid.collect {
                    val hasBoard = it.state != GameState.CALCULATING_NEW_GRID && it.state != GameState.NO_GAME
                    binding.root.visibility = if (hasBoard) View.VISIBLE else View.INVISIBLE
                    if (hasBoard) {
                        updateDifficulty()
                        updateTimerVisibility(it.state)
                    }
                }
            }
        }
    }

    private fun updateTimerVisibility(state: GameState) {
        binding.playtime.visibility =
            if (showtimer || state in listOf(GameState.SOLVED, GameState.ALREADY_SOLVED)) {
                View.VISIBLE
            } else {
                View.INVISIBLE
            }
    }

    private fun updateDifficulty() {
        val tier = difficultyService.difficultyOfGrid(game.grid)
        val difficulty = binding.difficulty
        val name = tier?.let { getString(it.difficultyLabel()) } ?: getString(R.string.difficulty_unrated)
        val label = getString(R.string.puzzle_size_and_difficulty, game.grid.variant.width, game.grid.variant.height, name)
        if (tier == null) {
            difficulty.text = label
            difficulty.contentDescription = null
        } else {
            val count = tier.ordinal + 1
            difficulty.text = getString(R.string.game_setting_difficulty_with_stars, label, "★".repeat(count))
            difficulty.contentDescription = resources.getQuantityString(R.plurals.game_setting_difficulty_stars, count, label, count)
        }
        binding.playtime.text = Utils.displayableGameDuration(game.grid.playTime)
    }

    override fun playTimeUpdated() {
        activity?.runOnUiThread {
            if (this::binding.isInitialized) {
                binding.playtime.text = Utils.displayableGameDuration(game.grid.playTime)
            }
        }
    }
}
