package org.piepmeyer.gauguin.ui.main

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.calculation.GridCalculationService
import org.piepmeyer.gauguin.calculation.GridCalculationState
import org.piepmeyer.gauguin.game.FastFinishingModeState
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.GameSolvedListener
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.preferences.ApplicationPreferences

enum class GameState {
    NO_GAME,
    PLAYING,
    CALCULATING_NEW_GRID,
    SOLVED,
    ALREADY_SOLVED,
}

data class GameStateWithGrid(
    val state: GameState,
    val grid: Grid,
)

private val logger = KotlinLogging.logger {}

class MainViewModel(
    val applicationScope: CoroutineScope,
) : KoinComponent,
    GameSolvedListener {
    private val calculationService: GridCalculationService by inject()
    private val game: Game by inject()
    private val preferences: ApplicationPreferences by inject()

    private val mutableGameStateWithGrid = MutableStateFlow(calculateGameStateWithGridFromCurrentGrid())
    private val mutableKeepScreenOnState =
        MutableStateFlow(mutableGameStateWithGrid.value.state == GameState.PLAYING && preferences.keepScreenOn())

    val gameStateWithGrid: StateFlow<GameStateWithGrid> = mutableGameStateWithGrid.asStateFlow()
    val fastFinishingModeState: StateFlow<FastFinishingModeState> = game.fastFinishingModeState
    val keepScreenOnState: StateFlow<Boolean> = mutableKeepScreenOnState.asStateFlow()

    val currentGridState: StateFlow<GridCalculationState> = calculationService.currentGridState
    val nextGridState: StateFlow<GridCalculationState>

    init {
        applicationScope.launch {
            calculationService.currentGridState.collect {
                logger.debug { "Current grid calculation state: $it" }

                when (it) {
                    GridCalculationState.CALCULATED, GridCalculationState.UNAVAILABLE -> {
                        mutableGameStateWithGrid.value = calculateGameStateWithGridFromCurrentGrid()
                    }

                    GridCalculationState.CURRENTLY_CALCULATING -> {
                        mutableGameStateWithGrid.value = GameStateWithGrid(GameState.CALCULATING_NEW_GRID, game.grid)
                    }
                }

                updateKeepScreenOn()
            }
        }

        nextGridState = calculationService.nextGridState

        applicationScope.launch {
            game.gridState.collect {
                mutableGameStateWithGrid.value = calculateGameStateWithGridFromCurrentGrid()
                updateKeepScreenOn()
            }
        }

        game.addGameSolvedHandler(this)
        game.addGameReopenedHandler(::restartedGame)
    }

    private fun updateKeepScreenOn() {
        mutableKeepScreenOnState.value = mutableGameStateWithGrid.value.state == GameState.PLAYING && preferences.keepScreenOn()
    }

    private fun calculateGameStateWithGridFromCurrentGrid() =
        GameStateWithGrid(
            when {
                calculationService.currentGridState.value == GridCalculationState.CURRENTLY_CALCULATING -> GameState.CALCULATING_NEW_GRID
                game.grid.cages.isEmpty() -> GameState.NO_GAME
                game.grid.isSolved() -> GameState.ALREADY_SOLVED
                else -> GameState.PLAYING
            },
            game.grid,
        )

    override fun puzzleSolved() {
        mutableGameStateWithGrid.value = GameStateWithGrid(GameState.SOLVED, game.grid)
        updateKeepScreenOn()
    }

    fun restartedGame() {
        mutableGameStateWithGrid.value = calculateGameStateWithGridFromCurrentGrid()
        updateKeepScreenOn()
    }
}
