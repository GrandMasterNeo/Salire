package org.piepmeyer.gauguin.calculation

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.piepmeyer.gauguin.DebugVariantService
import org.piepmeyer.gauguin.creation.GridCalculatorFactory
import org.piepmeyer.gauguin.difficulty.ensureDifficultyCalculated
import org.piepmeyer.gauguin.difficulty.human.HumanDifficultyCalculatorFactory
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.options.GameVariant

enum class GridCalculationState {
    CALCULATED,
    CURRENTLY_CALCULATING,
}

class GridCalculationService(
    variant: GameVariant,
    private val humanDifficultyFactory: HumanDifficultyCalculatorFactory,
    private val debugService: DebugVariantService,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val calculate: suspend (GameVariant) -> Grid = { GridCalculatorFactory().createCalculator(it).calculate() },
) {
    private val lock = Any()
    private var activeVariant = variant
    private var currentGridJob: Job? = null
    private var nextGridJob: Job? = null
    private var currentRequest = 0L
    private var nextRequest = 0L
    private var nextGrid: Grid? = null

    var variant: GameVariant
        get() = synchronized(lock) { activeVariant }
        set(value) = synchronized(lock) {
            if (activeVariant != value) {
                stopCalculations()
                activeVariant = value
            }
        }

    private val mutableCurrentGridState = MutableStateFlow(GridCalculationState.CALCULATED)
    private val mutableNextGridState = MutableStateFlow(GridCalculationState.CALCULATED)
    val currentGridState: StateFlow<GridCalculationState> = mutableCurrentGridState.asStateFlow()
    val nextGridState: StateFlow<GridCalculationState> = mutableNextGridState.asStateFlow()

    fun simulateNextGridCalculating() {
        mutableNextGridState.value = GridCalculationState.CURRENTLY_CALCULATING
    }

    fun calculateCurrentGrid(variant: GameVariant, scope: CoroutineScope, onCreated: (Grid) -> Unit) {
        synchronized(lock) {
            stopCalculations()
            activeVariant = variant
            val request = ++currentRequest
            mutableCurrentGridState.value = GridCalculationState.CURRENTLY_CALCULATING
            currentGridJob = scope.launch(dispatcher) {
                try {
                    val grid = calculate(variant)
                    synchronized(lock) {
                        ensureActive()
                        if (request == currentRequest) onCreated(grid)
                    }
                } finally {
                    synchronized(lock) {
                        if (request == currentRequest) mutableCurrentGridState.value = GridCalculationState.CALCULATED
                    }
                }
            }
        }
    }

    fun calculateNextGrid(scope: CoroutineScope) {
        synchronized(lock) {
            val request = ++nextRequest
            nextGridJob?.cancel()
            nextGrid = null
            val requestedVariant = activeVariant
            mutableNextGridState.value = GridCalculationState.CURRENTLY_CALCULATING
            nextGridJob = scope.launch(dispatcher) {
                try {
                    val grid = calculate(requestedVariant)
                    ensureActive()
                    grid.ensureDifficultyCalculated()
                    if (debugService.isDebuggable()) humanDifficultyFactory.createCalculator(grid).ensureDifficultyCalculated()
                    synchronized(lock) {
                        ensureActive()
                        if (request == nextRequest) nextGrid = grid
                    }
                } finally {
                    synchronized(lock) {
                        if (request == nextRequest) mutableNextGridState.value = GridCalculationState.CALCULATED
                    }
                }
            }
        }
    }

    fun peekNextGrid(variant: GameVariant): Grid? = synchronized(lock) { nextGrid?.takeIf { it.variant == variant } }

    fun consumeNextGrid(variant: GameVariant): Grid? = synchronized(lock) {
        peekNextGrid(variant)?.also { nextGrid = null }
    }

    fun consumeNextGridIfMatching(gridToBeConsumed: Grid) {
        synchronized(lock) {
            if (nextGrid?.puzzleId == gridToBeConsumed.puzzleId) nextGrid = null
        }
    }

    fun stopCalculations() {
        synchronized(lock) {
            currentRequest++
            nextRequest++
            currentGridJob?.cancel()
            nextGridJob?.cancel()
            currentGridJob = null
            nextGridJob = null
            nextGrid = null
            mutableCurrentGridState.value = GridCalculationState.CALCULATED
            mutableNextGridState.value = GridCalculationState.CALCULATED
        }
    }

    fun setCurrentGridCalculatingForTest() {
        mutableCurrentGridState.value = GridCalculationState.CURRENTLY_CALCULATING
    }
}
