package org.piepmeyer.gauguin.game

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.piepmeyer.gauguin.calculation.GridCalculationService
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.game.save.SaveGame
import org.piepmeyer.gauguin.game.save.SavedGamesService
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.GameVariant
import org.piepmeyer.gauguin.preferences.ApplicationPreferences
import org.piepmeyer.gauguin.preferences.StatisticsManagerWriting
import java.io.File
import kotlin.time.Duration.Companion.milliseconds

class GameLifecycle(
    saveGameDirectory: File,
    private val scope: CoroutineScope,
    @InjectedParam private val game: Game,
    @InjectedParam private val applicationPreferences: ApplicationPreferences,
    @InjectedParam private val calculationService: GridCalculationService,
    @InjectedParam private val statisticsManager: StatisticsManagerWriting,
    private val savedGamesService: SavedGamesService = SavedGamesService(saveGameDirectory),
) {
    private var starttime: Long = 0
    private var playTimeListeners = mutableListOf<PlayTimeListener>()
    private var playTimer: Job? = null
    private var pendingLoad: Job? = null
    private var pendingGeneration: GridGenerationRequest? = null
    @Volatile
    private var activeNamedSave: String? = null

    val gridState get() = game.gridState

    init {
        game.addGameVipSolvedHandler {
            gameSolved()
        }
        game.addGameReopenedHandler { gameWasLoaded() }
        savedGamesService.addDeletionListener { deleted ->
            if (activeNamedSave == deleted) game.invalidateDeduction()
        }
    }

    fun addPlayTimeListener(listener: PlayTimeListener) {
        playTimeListeners += listener
    }

    fun removePlayTimeListener(listener: PlayTimeListener) {
        playTimeListeners -= listener
    }

    private fun gameSolved() {
        stopGameTimer()
        game.grid.playTime = (System.currentTimeMillis() - starttime).milliseconds

        informPlayTimeListeners()
    }

    private fun gameWasLoaded() {
        stopGameTimer()
        if (game.grid.isActive && !game.grid.isSolved()) {
            starttime = System.currentTimeMillis() - game.grid.playTime.inWholeMilliseconds
            startGameTimer()
        }
    }

    fun pauseGame() {
        stopGameTimer()

        if (game.grid.isActive) {
            game.grid.playTime = (System.currentTimeMillis() - starttime).milliseconds
        }
    }

    fun saveCurrentGame() {
        savedGamesService.saveGrid(game.grid, SaveGame.SAVEGAME_AUTO_NAME)
    }

    fun resumeGame() {
        gameWasLoaded()
    }

    private fun startNewGrid() {
        prepareNewGrid()

        starttime = System.currentTimeMillis()
        startGameTimer()
    }

    fun prepareNewGrid() {
        if (applicationPreferences.addPencilsAtStart()) game.addPencilsAtNewGame()
        if (applicationPreferences.fillSingleCagesAtStart()) game.fillSingleCagesInNewGrid()
    }

    private fun startGameTimer() {
        stopGameTimer()

        val timedGrid = game.grid
        val startedAt = starttime
        playTimer = scope.launch {
            while (isActive && game.grid === timedGrid && timedGrid.isActive) {
                timedGrid.playTime = (System.currentTimeMillis() - startedAt).milliseconds
                informPlayTimeListeners()
                delay(500.milliseconds)
            }
        }
    }

    fun stoppGameTimerAndResetGameTime() {
        stopGameTimer()

        game.grid.playTime = 0.milliseconds

        informPlayTimeListeners()
    }

    private fun informPlayTimeListeners() {
        playTimeListeners.forEach { it.playTimeUpdated() }
    }

    private fun stopGameTimer() {
        playTimer?.cancel()
        playTimer = null
    }

    private fun cancelPendingLoad() {
        pendingLoad?.cancel()
        pendingLoad = null
    }

    suspend fun postNewCalculatedGame(startedFromMainActivityWithSameVariant: Boolean) {
        cancelPendingLoad()
        val variant = gridVariantForNewGame(startedFromMainActivityWithSameVariant)
        val request = GridGenerationRequest(
            variant,
            !variant.gridSize.isSquare || applicationPreferences.mergingCageAlgorithm,
        )
        startFromRequest(request)
    }

    private fun startFromRequest(request: GridGenerationRequest) {
        pendingGeneration = request
        val cached = calculationService.consumeNextGrid(request)
        if (cached != null) {
            activateGeneratedGame(cached, request)
        } else {
            calculationService.calculateCurrentGrid(request, scope) { activateGeneratedGame(it, request) }
        }
    }

    private fun activateGeneratedGame(grid: Grid, request: GridGenerationRequest) {
        endCurrentGame()
        startNewGame(grid)
        calculationService.calculateNextGrid(request, scope)
    }

    fun cancelNewGame() {
        pendingGeneration = null
        calculationService.stopCalculations()
    }

    fun retryNewGame() {
        pendingGeneration?.let(::startFromRequest)
    }

    private fun gridVariantForNewGame(startedFromMainActivityWithSameVariant: Boolean): GameVariant =
        if (startedFromMainActivityWithSameVariant) {
            game.grid.variant
        } else {
            GameVariant(
                GridSize(
                    applicationPreferences.gridWidth,
                    applicationPreferences.gridHeigth,
                ),
                applicationPreferences.gameOptionsVariant,
            )
        }

    suspend fun loadGame(saveGameFile: File): Boolean = coroutineScope {
        cancelPendingLoad()
        cancelNewGame()
        val request = coroutineContext[Job]!!
        pendingLoad = request
        try {
            savedGamesService.loadGrid(saveGameFile.name) {
                ensureActive()
                activeNamedSave = saveGameFile.name
                game.useGrid(it)
                gameWasLoaded()
            }
        } finally {
            if (pendingLoad === request) pendingLoad = null
        }
    }

    fun startNewGame(grid: Grid) {
        cancelPendingLoad()
        activeNamedSave = null
        cancelNewGame()
        stopGameTimer()
        grid.isActive = true

        game.useGrid(grid)
        startNewGrid()
    }

    suspend fun startNewCalculatedGame(
        mayBeCalculatedGrid: Grid?,
        request: GridGenerationRequest,
    ) {
        cancelPendingLoad()
        if (mayBeCalculatedGrid != null) {
            activateGeneratedGame(mayBeCalculatedGrid, request)
        } else {
            startFromRequest(request)
        }
    }

    fun restartGame() {
        cancelPendingLoad()
        activeNamedSave = null
        cancelNewGame()
        stopGameTimer()
        game.useGrid(game.grid)
        game.restartGame()

        startNewGrid()
    }

    fun endCurrentGame() {
        if (!game.grid.deductionCompletionRecorded) statisticsManager.endCurrentGame(game.grid)
    }
}
