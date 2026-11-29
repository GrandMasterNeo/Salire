package org.piepmeyer.gauguin.ui.newgame

import android.os.Bundle
import android.transition.TransitionManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.calculation.GenerationConfigurationIssue
import org.piepmeyer.gauguin.calculation.GridPreviewState
import org.piepmeyer.gauguin.databinding.FragmentNewGameGridShapeOptionsBinding
import org.piepmeyer.gauguin.preferences.ApplicationPreferences
import org.piepmeyer.gauguin.grid.Grid
import kotlin.math.min
import kotlin.math.roundToInt

class GridShapeOptionsFragment :
    Fragment(R.layout.fragment_new_game_grid_shape_options),
    KoinComponent {
    private val applicationPreferences: ApplicationPreferences by inject()
    private val viewModel: NewGameViewModel by activityViewModel()
    private var squareOnlyMode = false
    private lateinit var binding: FragmentNewGameGridShapeOptionsBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentNewGameGridShapeOptionsBinding.inflate(inflater, parent, false)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        binding.newGridPreview.isPreviewMode = true
        binding.newGridPreview.updateTheme()
        binding.previewStatus.setOnClickListener { viewModel.retryPreview() }
        squareOnlyMode = applicationPreferences.squareOnlyGrid

        binding.squareRectangularToggleGroup.check(
            if (squareOnlyMode) {
                binding.squareButton.id
            } else {
                binding.rectangularButton.id
            },
        )
        binding.squareRectangularToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                squareOnlyChanged(checkedId == binding.squareButton.id)
            }
        }

        if (resources.getBoolean(R.bool.debuggable)) {
            binding.newGameNewAlgorithmSwitch.visibility = View.VISIBLE
            binding.newGameNewAlgorithmSwitch.isChecked = applicationPreferences.mergingCageAlgorithm
            binding.newGameNewAlgorithmSwitch.setOnCheckedChangeListener { _, isChecked ->
                applicationPreferences.mergingCageAlgorithm = isChecked
                viewModel.clearGrids()
            }
        }

        binding.widthslider.value = applicationPreferences.gridWidth.coerceIn(3, 11).toFloat()
        binding.heigthslider.value = if (squareOnlyMode) binding.widthslider.value
            else applicationPreferences.gridHeigth.coerceIn(3, 11).toFloat()
        binding.widthslider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) sizeSliderChanged(value)
        }
        binding.heigthslider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) sizeSliderChanged(value)
        }
        setVisibilityOfHeightSlider(false)

        lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.previewGridState.collect {
                    previewGridCalculated(it)
                }
            }
        }

        lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.gameVariantState.collect {
                    updateGridSizeLabel()
                    previewGridCalculated(viewModel.previewGridState.value)
                }
            }
        }
    }

    private fun updateGridSizeLabel() {
        val variant = viewModel.gameVariantState.value.variant

        binding.newGameGridSize.text =
            if (squareOnlyMode) {
                resources.getString(R.string.game_setting_new_grid_shape_size_square, variant.width)
            } else {
                resources.getString(R.string.game_setting_new_grid_shape_size_rectangular, variant.width, variant.height)
            }
    }

    private fun sizeSliderChanged(value: Float) {
        if (squareOnlyMode) {
            binding.widthslider.value = value
            binding.heigthslider.value = value
        }
        applicationPreferences.gridWidth = binding.widthslider.value.roundToInt()
        applicationPreferences.gridHeigth = binding.heigthslider.value.roundToInt()

        viewModel.calculateGrid()
    }

    private fun squareOnlyChanged(isChecked: Boolean) {
        squareOnlyMode = isChecked
        applicationPreferences.squareOnlyGrid = isChecked
        if (squareOnlyMode) {
            val squareSize = min(binding.widthslider.value, binding.heigthslider.value)
            binding.widthslider.value = squareSize
            binding.heigthslider.value = squareSize
            applicationPreferences.gridWidth = binding.widthslider.value.roundToInt()
            applicationPreferences.gridHeigth = binding.heigthslider.value.roundToInt()
        }
        viewModel.calculateGrid()
        updateGridSizeLabel()
        setVisibilityOfHeightSlider(animate = true)
    }

    private fun setVisibilityOfHeightSlider(animate: Boolean) {
        if (animate) {
            TransitionManager.beginDelayedTransition(binding.root)
        }

        if (squareOnlyMode) {
            binding.heigthslider.visibility = View.GONE
        } else {
            binding.heigthslider.visibility = View.VISIBLE
        }
    }

    private fun previewGridCalculated(gridPreview: GridPreviewState) {
        val gridToPreview =
            when (gridPreview) {
                is GridPreviewState.GridPreviewNoGridAvailableYet -> null
                is GridPreviewState.GridPreviewStillCalculatingWithoutPreview -> null
                is GridPreviewState.GridPreviewUnavailable -> null
                is GridPreviewState.GridPreviewCalculated -> gridPreview.grid.takeIf { it.variant == viewModel.gameVariantState.value.variant }
            }

        binding.newGridPreview.let {
            if (!it.isPreviewMode) return
            binding.previewStatus.apply {
                when (gridPreview) {
                    is GridPreviewState.GridPreviewStillCalculatingWithoutPreview -> {
                        setText(R.string.preview_generating)
                        isClickable = false
                        visibility = View.VISIBLE
                    }
                    is GridPreviewState.GridPreviewUnavailable -> {
                        setText(R.string.preview_unavailable)
                        isClickable = true
                        visibility = View.VISIBLE
                    }
                    is GridPreviewState.GridPreviewNoGridAvailableYet -> {
                        val state = viewModel.gameVariantState.value
                        val message = if (state.selectedDifficulty == null) R.string.preview_choose_difficulty else
                            when (viewModel.configurationIssue(state)) {
                                GenerationConfigurationIssue.SingletonConflict -> R.string.generation_singleton_conflict
                                GenerationConfigurationIssue.Uncalibrated -> R.string.generation_uncalibrated
                                GenerationConfigurationIssue.BoardSize, GenerationConfigurationIssue.NumberDomain,
                                GenerationConfigurationIssue.DifficultySelection -> R.string.generation_invalid_options
                                null -> null
                            }
                        isClickable = false
                        visibility = if (message == null) View.GONE else View.VISIBLE
                        message?.let(::setText)
                    }
                    else -> visibility = View.GONE
                }
            }
            binding.previewLabel.visibility = if (gridToPreview != null) View.VISIBLE else View.INVISIBLE
            it.visibility =
                if (gridToPreview != null) {
                    View.VISIBLE
                } else {
                    View.INVISIBLE
                }
            if (gridToPreview != null) {
                it.grid = gridToPreview
                it.invalidate()
            } else {
                it.clearPreviewGrid()
            }
        }
    }

    fun showStartedGrid(grid: Grid) {
        binding.previewStatus.visibility = View.GONE
        binding.previewLabel.visibility = View.INVISIBLE
        binding.newGridPreview.apply {
            isPreviewMode = false
            this.grid = grid
            visibility = View.VISIBLE
            invalidate()
        }
    }

    override fun onDestroyView() {
        binding.newGridPreview.clearPreviewGrid()
        super.onDestroyView()
    }
}
