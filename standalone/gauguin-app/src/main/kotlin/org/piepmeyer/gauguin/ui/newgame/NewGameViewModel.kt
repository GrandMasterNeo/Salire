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
import org.piepmeyer.gauguin.calculation.GenerationConfigurationIssue
import org.piepmeyer.gauguin.calculation.GridCalculationService
import org.piepmeyer.gauguin.calculation.GridPreviewCalculationService
import org.piepmeyer.gauguin.calculation.GridPreviewState
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.game.GameLifecycle
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.DifficultySetting
import org.piepmeyer.gauguin.options.DigitSetting
import org.piepmeyer.gauguin.options.NumeralSystem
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

data class GridVariantState(
    val variant: GameVariant,
    val calculationAlgorithm: GridCalculationAlgorithm,
) {
    val selectedDifficulty: DifficultySetting? = variant.options.difficultiesSetting.singleOrNull()

    fun generationRequest(): GridGenerationRequest? = selectedDifficulty?.let {
        GridGenerationRequest(variant, calculationAlgorithm == GridCalculationAlgorithm.MergingCages)
    }
}

class NewGameViewModel(
    @InjectedParam val calculationService: GridCalculationService,
    @InjectedParam val applicationPreferences: ApplicationPreferences,
    @InjectedParam val gameLifecycle: GameLifecycle,
) : ViewModel(),
    KoinComponent {
    private val previewService =
        GridPreviewCalculationService(calculationService, viewModelScope, debounceMillis = 180)

    private val mutableGameVariantState = MutableStateFlow(gridVariantState())
    val gameVariantState: StateFlow<GridVariantState> = mutableGameVariantState.asStateFlow()
    val previewGridState: StateFlow<GridPreviewState> = previewService.previewGridState

    init {
        viewModelScope.launch {
            gameLifecycle.gridState.drop(1).collect { previewService.clearGrids() }
        }
        refreshPreview(mutableGameVariantState.value)
    }

    override fun onCleared() {
        previewService.clearGrids()
    }

    private fun gridVariantState(): GridVariantState {
        val gameVariant = gameVariant()
        val useMergingAlgorithm = !gameVariant.gridSize.isSquare || applicationPreferences.mergingCageAlgorithm

        return GridVariantState(gameVariant, GridCalculationAlgorithm.fromMerging(useMergingAlgorithm))
    }

    private fun gameVariant(): GameVariant =
        GameVariant(
            GridSize(
                applicationPreferences.gridWidth.coerceIn(3, 11),
                if (applicationPreferences.squareOnlyGrid) applicationPreferences.gridWidth.coerceIn(3, 11)
                else applicationPreferences.gridHeigth.coerceIn(3, 11),
            ),
            applicationPreferences.gameOptionsVariant.copy(
                digitSetting = DigitSetting.FIRST_DIGIT_ONE,
                numeralSystem = NumeralSystem.Decimal,
            ),
        )

    fun calculateGrid() {
        val oldState = mutableGameVariantState.value
        val newState = gridVariantState()

        if (oldState != newState) {
            mutableGameVariantState.value = newState
            refreshPreview(newState)
        }
    }

    fun configurationIssue(state: GridVariantState): GenerationConfigurationIssue? =
        state.generationRequest()?.let(calculationService::configurationIssue)

    fun canStart(state: GridVariantState) = state.selectedDifficulty != null && configurationIssue(state) == null

    suspend fun startNewGame(): Grid? {
        val request = checkNotNull(gridVariantState().generationRequest())
        val grid = previewService.consumeGrid(request)

        gameLifecycle.startNewCalculatedGame(grid, request)

        return grid
    }

    fun retryPreview() = refreshPreview(mutableGameVariantState.value)

    fun clearGrids() {
        previewService.clearGrids()
        val state = gridVariantState()
        mutableGameVariantState.value = state
        refreshPreview(state)
    }

    fun singleCellOptionsAvailable(): Boolean = mutableGameVariantState.value.calculationAlgorithm == GridCalculationAlgorithm.RandomGrid

    fun chooseDifficulty(difficulty: DifficultySetting) {
        applicationPreferences.difficultiesSetting = setOf(difficulty)
        calculateGrid()
    }

    private fun refreshPreview(state: GridVariantState) {
        val request = state.generationRequest()
        if (request == null || calculationService.configurationIssue(request) != null) {
            previewService.clearGrids()
        } else {
            previewService.calculateGrid(request)
        }
    }
}
