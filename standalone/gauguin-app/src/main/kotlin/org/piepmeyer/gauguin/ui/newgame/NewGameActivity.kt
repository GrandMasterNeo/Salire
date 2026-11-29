package org.piepmeyer.gauguin.ui.newgame

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintSet
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.databinding.ActivityNewgameBinding
import org.piepmeyer.gauguin.ui.ActivityUtils
import org.piepmeyer.gauguin.ui.fitSystemInsets
import kotlin.math.roundToInt

class NewGameActivity : AppCompatActivity() {
    private val activityUtils: ActivityUtils by inject()
    private val viewModel: NewGameViewModel by viewModel()
    private lateinit var binding: ActivityNewgameBinding
    private lateinit var shapeOptionsFragment: GridShapeOptionsFragment
    private var lastPaneSizing: NewGamePaneSizing? = null
    private var starting = false

    public override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        activityUtils.configureTheme(this)
        binding = ActivityNewgameBinding.inflate(layoutInflater)
        setContentView(binding.root)
        activityUtils.configureMainContainerBackground(binding.root)
        activityUtils.configureRootView(binding.root)
        activityUtils.configureFullscreen(this)
        binding.root.fitSystemInsets()

        binding.startnewgame.isEnabled = viewModel.gameVariantState.value.generationRequest() != null
        binding.startnewgame.setOnClickListener {
            val request = viewModel.gameVariantState.value.generationRequest() ?: return@setOnClickListener
            if (!starting) {
                starting = true
                binding.startnewgame.isEnabled = false
                lifecycleScope.launch { startNewGame(request) }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.gameVariantState.collect { binding.startnewgame.isEnabled = !starting && it.generationRequest() != null }
            }
        }

        val existing = supportFragmentManager.findFragmentById(R.id.newGameGridShapeOptions) as? GridShapeOptionsFragment
        shapeOptionsFragment = existing ?: GridShapeOptionsFragment().also {
            supportFragmentManager.commit {
                replace(R.id.newGameOptions, GridCellOptionsFragment())
                replace(R.id.newGameGridShapeOptions, it)
            }
        }
        binding.root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> layoutPanes() }
        binding.startnewgame.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> layoutPanes() }
    }

    private fun layoutPanes() {
        val root = binding.root
        val density = resources.displayMetrics.density
        val margin = (12 * density).roundToInt()
        val gap = (8 * density).roundToInt()
        val width = root.width - root.paddingLeft - root.paddingRight - 2 * margin
        val height = binding.startnewgame.top - root.paddingTop - 2 * gap
        if (width <= 0 || height <= 0) return
        val sizing = newGamePaneSizing(width, height, density)
        if (sizing == lastPaneSizing) return
        lastPaneSizing = sizing

        val preview = R.id.newGameGridShapeOptions
        val options = R.id.newGameOptions
        val start = R.id.startnewgame
        val parent = ConstraintSet.PARENT_ID
        val set = ConstraintSet()
        set.clone(root)
        set.clear(preview)
        set.clear(options)
        set.connect(preview, ConstraintSet.START, parent, ConstraintSet.START, margin)
        set.connect(preview, ConstraintSet.TOP, parent, ConstraintSet.TOP)
        set.connect(options, ConstraintSet.END, parent, ConstraintSet.END, margin)
        set.connect(options, ConstraintSet.BOTTOM, start, ConstraintSet.TOP, gap)
        set.constrainWidth(preview, ConstraintSet.MATCH_CONSTRAINT)
        set.constrainHeight(options, ConstraintSet.MATCH_CONSTRAINT)

        if (sizing.besidePreview) {
            set.connect(preview, ConstraintSet.END, options, ConstraintSet.START, gap)
            set.connect(preview, ConstraintSet.BOTTOM, start, ConstraintSet.TOP, gap)
            set.connect(options, ConstraintSet.TOP, parent, ConstraintSet.TOP)
            set.constrainHeight(preview, ConstraintSet.MATCH_CONSTRAINT)
            set.constrainWidth(options, sizing.fixedPaneSize)
        } else {
            set.connect(preview, ConstraintSet.END, parent, ConstraintSet.END, margin)
            set.connect(options, ConstraintSet.START, parent, ConstraintSet.START, margin)
            set.connect(options, ConstraintSet.TOP, preview, ConstraintSet.BOTTOM, gap)
            set.constrainHeight(preview, sizing.fixedPaneSize)
            set.constrainWidth(options, ConstraintSet.MATCH_CONSTRAINT)
        }
        set.applyTo(root)
    }

    private suspend fun startNewGame(request: GridGenerationRequest) {
        val grid = viewModel.startNewGame(request)
        if (grid != null) {
            shapeOptionsFragment.showStartedGrid(grid)
            finishAfterTransition()
        } else {
            finish()
        }
    }
}
