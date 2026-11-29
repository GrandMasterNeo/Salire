package org.piepmeyer.gauguin.ui.newgame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.component.KoinComponent
import org.piepmeyer.gauguin.calculation.GridCalculationService
import org.piepmeyer.gauguin.calculation.GridPreviewCalculationService
import org.piepmeyer.gauguin.calculation.GridPreviewState
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.game.GameLifecycle
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.DifficultySetting
import org.piepmeyer.gauguin.options.GameVariant
import org.piepmeyer.gauguin.preferences.ApplicationPreferences

enum class GridCalculationAlgorithm {
    RandomGrid,
    MergingCages,
    ;

    companion object {
        fun fromMerging(useMergingAlgorithm: Boolean): GridCalculationAlgorithm = if (useMergingAlgorithm) MergingCages else RandomGrid
    }
}

enum class DifficultySelectionState {
    SINGLE_SELECTION,
    MULTI_SELECTION,
}

data class GridVariantState(
    val variant: GameVariant,
    val calculationAlgorithm: GridCalculationAlgorithm,
)

class NewGameViewModel(
    @InjectedParam val calculationService: GridCalculationService,
    @InjectedParam val applicationPreferences: ApplicationPreferences,
    @InjectedParam val gameLifecycle: GameLifecycle,
) : ViewModel(),
    KoinComponent {
    private val previewService =
        GridPreviewCalculationService(calculationService, viewModelScope, debounceMillis = 180)

    init {
        if (applicationPreferences.difficultiesSetting.isEmpty()) {
            applicationPreferences.difficultiesSetting = setOf(DifficultySetting.REFINEMENT)
        }
    }

    private val mutableGameVariantState = MutableStateFlow(gridVariantState())
    private val mutableDifficultySelectionState = MutableStateFlow(initialDifficultySelectionState())

    val gameVariantState: StateFlow<GridVariantState> = mutableGameVariantState.asStateFlow()
    val difficultySelectionState: StateFlow<DifficultySelectionState> = mutableDifficultySelectionState.asStateFlow()
    val previewGridState: StateFlow<GridPreviewState> = previewService.previewGridState

    init {
        viewModelScope.launch {
            gameLifecycle.gridState.drop(1).collect { previewService.clearGrids() }
        }
        previewService.calculateGrid(mutableGameVariantState.value.generationRequest())
    }

    private fun GridVariantState.generationRequest() =
        GridGenerationRequest(variant, calculationAlgorithm == GridCalculationAlgorithm.MergingCages)

    override fun onCleared() {
        previewService.clearGrids()
    }

    private fun gridVariantState(): GridVariantState {
        val gameVariant = gameVariant()
        val useMergingAlgorithm = !gameVariant.gridSize.isSquare || applicationPreferences.mergingCageAlgorithm

        return GridVariantState(gameVariant, GridCalculationAlgorithm.fromMerging(useMergingAlgorithm))
    }

    private fun initialDifficultySelectionState(): DifficultySelectionState =
        if (applicationPreferences.difficultiesSetting.size == 1) {
            DifficultySelectionState.SINGLE_SELECTION
        } else {
            DifficultySelectionState.MULTI_SELECTION
        }

    private fun gameVariant(): GameVariant =
        GameVariant(
            GridSize(
                applicationPreferences.gridWidth,
                applicationPreferences.gridHeigth,
            ),
            applicationPreferences.gameOptionsVariant,
        )

    fun calculateGrid() {
        val oldState = mutableGameVariantState.value
        val newState = gridVariantState()

        if (oldState != newState) {
            mutableGameVariantState.value = newState
            previewService.calculateGrid(newState.generationRequest())
        }
    }

    suspend fun startNewGame(): Grid? {
        val request = gridVariantState().generationRequest()
        val grid = previewService.consumeGrid(request)

        gameLifecycle.startNewCalculatedGame(grid, request)

        return grid
    }

    fun retryPreview() = previewService.calculateGrid(mutableGameVariantState.value.generationRequest())

    fun clearGrids() {
        previewService.clearGrids()
        val state = gridVariantState()
        mutableGameVariantState.value = state
        previewService.calculateGrid(state.generationRequest())
    }

    fun singleCellOptionsAvailable(): Boolean = mutableGameVariantState.value.calculationAlgorithm == GridCalculationAlgorithm.RandomGrid

    fun updateDifficultyMultiSelection(value: DifficultySelectionState) {
        if (mutableDifficultySelectionState.value == value) return

        val selected = applicationPreferences.difficultiesSetting
        if (value == DifficultySelectionState.SINGLE_SELECTION && selected.size != 1) {
            applicationPreferences.difficultiesSetting = setOf(
                if (DifficultySetting.REFINEMENT in selected) {
                    DifficultySetting.REFINEMENT
                } else {
                    DifficultySetting.entries.firstOrNull { it in selected } ?: DifficultySetting.REFINEMENT
                },
            )
        }

        mutableDifficultySelectionState.value = value
        calculateGrid()
    }
}
