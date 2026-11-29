package org.piepmeyer.gauguin.calculation

import io.github.oshai.kotlinlogging.KotlinLogging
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
import kotlinx.coroutines.withTimeoutOrNull
import org.piepmeyer.gauguin.creation.GridCalculatorFactory
import org.piepmeyer.gauguin.creation.GridGenerationBudgetExceeded
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.grid.Grid

private val logger = KotlinLogging.logger {}

enum class GridCalculationState {
    CALCULATED,
    CURRENTLY_CALCULATING,
    UNAVAILABLE,
}

enum class GeneratedPuzzleDecision {
    Accepted, ConfigurationMismatch, DifficultyMismatch, SingletonCountOutsideProfile, PublicConstraintsUnavailable, ProofUnavailable,
}

fun interface GeneratedPuzzleAcceptance {
    suspend fun evaluate(request: GridGenerationRequest, grid: Grid): GeneratedPuzzleDecision
}

class GridCalculationService(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val acceptance: GeneratedPuzzleAcceptance,
    private val currentBudgetMillis: Long = 30_000,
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
                val grid = withContext(dispatcher) { generateWithinBudget(request, currentBudgetMillis) }
                synchronized(lock) {
                    ensureActive()
                    if (id == currentRequest) {
                        if (grid == null) {
                            mutableCurrentGridState.value = GridCalculationState.UNAVAILABLE
                        } else {
                            onCreated(grid)
                        }
                    }
                }
            }.also {
                currentGridJob = it
                it.invokeOnCompletion {
                    synchronized(lock) {
                        if (id == currentRequest) {
                            currentGridJob = null
                            if (mutableCurrentGridState.value == GridCalculationState.CURRENTLY_CALCULATING) {
                                mutableCurrentGridState.value = GridCalculationState.CALCULATED
                            }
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
                val grid = generateWithinBudget(request, 8_000) ?: return@launch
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

    suspend fun calculatePreviewGrid(request: GridGenerationRequest): Grid? {
        synchronized(lock) {
            if (mutableCurrentGridState.value == GridCalculationState.CURRENTLY_CALCULATING) return null
            consumeNextGrid(request)?.let { return it }
            stopPrefetch()
        }
        return generateWithinBudget(request, 3_000)
    }

    private suspend fun generateWithinBudget(request: GridGenerationRequest, budgetMillis: Long): Grid? {
        val rejected = mutableMapOf<GeneratedPuzzleDecision, Int>()
        val grid = try {
            withTimeoutOrNull(budgetMillis) {
                repeat(128) {
                    ensureActive()
                    val candidate = calculate(request)
                    ensureActive()
                    val decision = if (candidate.variant == request.variant) acceptance.evaluate(request, candidate)
                    else GeneratedPuzzleDecision.ConfigurationMismatch
                    if (decision == GeneratedPuzzleDecision.Accepted) return@withTimeoutOrNull candidate
                    rejected[decision] = rejected.getOrDefault(decision, 0) + 1
                }
                null
            }
        } catch (exhausted: GridGenerationBudgetExceeded) {
            logger.debug { exhausted.message }
            null
        }
        if (grid == null || rejected.isNotEmpty()) {
            logger.debug {
                "Generation size=${request.variant.gridSize}, merge=${request.useMergingAlgorithm}, " +
                    "budgetMs=$budgetMillis, rejected=$rejected, available=${grid != null}"
            }
        }
        return grid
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
            currentGridJob?.cancel()
            currentGridJob = null
            mutableCurrentGridState.value = GridCalculationState.CALCULATED
            stopPrefetch()
        }
    }

    private fun stopPrefetch() {
        nextRequest++
        nextGridJob?.cancel()
        nextGridJob = null
        nextGrid = null
        mutableNextGridState.value = GridCalculationState.CALCULATED
    }

    fun setCurrentGridCalculatingForTest() {
        mutableCurrentGridState.value = GridCalculationState.CURRENTLY_CALCULATING
    }
}
