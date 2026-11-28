package org.piepmeyer.gauguin.calculation

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.piepmeyer.gauguin.DebugVariantService
import org.piepmeyer.gauguin.creation.GridCalculatorFactory
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.difficulty.ensureDifficultyCalculated
import org.piepmeyer.gauguin.difficulty.human.HumanDifficultyCalculatorFactory
import org.piepmeyer.gauguin.grid.Grid

enum class GridCalculationState {
    CALCULATED,
    CURRENTLY_CALCULATING,
}

class GridCalculationService(
    private val humanDifficultyFactory: HumanDifficultyCalculatorFactory,
    private val debugService: DebugVariantService,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val calculate: suspend (GridGenerationRequest) -> Grid = { GridCalculatorFactory().createCalculator(it).calculate() },
) {
    private val lock = Any()
    private var currentGridJob: Job? = null
    private var nextGridJob: Job? = null
    private var currentRequest = 0L
    private var nextRequest = 0L
    private var nextGrid: Pair<GridGenerationRequest, Grid>? = null

    private val mutableCurrentGridState = MutableStateFlow(GridCalculationState.CALCULATED)
    private val mutableNextGridState = MutableStateFlow(GridCalculationState.CALCULATED)
    val currentGridState: StateFlow<GridCalculationState> = mutableCurrentGridState.asStateFlow()
    val nextGridState: StateFlow<GridCalculationState> = mutableNextGridState.asStateFlow()

    fun calculateCurrentGrid(request: GridGenerationRequest, scope: CoroutineScope, onCreated: (Grid) -> Unit) {
        val job = synchronized(lock) {
            stopCalculations()
            val id = ++currentRequest
            mutableCurrentGridState.value = GridCalculationState.CURRENTLY_CALCULATING
            scope.launch(start = CoroutineStart.LAZY) {
                val grid = withContext(dispatcher) { calculate(request) }
                synchronized(lock) {
                    ensureActive()
                    if (id == currentRequest) onCreated(grid)
                }
            }.also {
                currentGridJob = it
                it.invokeOnCompletion {
                    synchronized(lock) {
                        if (id == currentRequest) {
                            currentGridJob = null
                            mutableCurrentGridState.value = GridCalculationState.CALCULATED
                        }
                    }
                }
            }
        }
        job.start()
    }

    fun calculateNextGrid(request: GridGenerationRequest, scope: CoroutineScope) {
        val job = synchronized(lock) {
            val id = ++nextRequest
            nextGridJob?.cancel()
            nextGrid = null
            mutableNextGridState.value = GridCalculationState.CURRENTLY_CALCULATING
            scope.launch(dispatcher, start = CoroutineStart.LAZY) {
                val grid = calculate(request)
                ensureActive()
                grid.ensureDifficultyCalculated()
                if (debugService.isDebuggable()) humanDifficultyFactory.createCalculator(grid).ensureDifficultyCalculated()
                synchronized(lock) {
                    ensureActive()
                    if (id == nextRequest) nextGrid = request to grid
                }
            }.also {
                nextGridJob = it
                it.invokeOnCompletion {
                    synchronized(lock) {
                        if (id == nextRequest) {
                            nextGridJob = null
                            mutableNextGridState.value = GridCalculationState.CALCULATED
                        }
                    }
                }
            }
        }
        job.start()
    }

    fun consumeNextGrid(request: GridGenerationRequest): Grid? = synchronized(lock) {
        val (cachedRequest, grid) = nextGrid ?: return@synchronized null
        if (cachedRequest != request) return@synchronized null
        nextGrid = null
        grid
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
