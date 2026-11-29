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
import org.piepmeyer.gauguin.creation.CandidateConstructionException
import org.piepmeyer.gauguin.creation.GenerationStageTimings
import org.piepmeyer.gauguin.creation.GridCalculatorFactory
import org.piepmeyer.gauguin.creation.GridGenerationBudgetExceeded
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.grid.Grid

private val logger = KotlinLogging.logger {}
private val exactOrProofRejections = setOf(
    GeneratedPuzzleDecision.Nonunique, GeneratedPuzzleDecision.Unsatisfiable,
    GeneratedPuzzleDecision.UniquenessUnverified, GeneratedPuzzleDecision.ProofUnavailable,
)

enum class GridCalculationState {
    CALCULATED,
    CURRENTLY_CALCULATING,
    UNAVAILABLE,
}

enum class GeneratedPuzzleDecision {
    Accepted, DifficultyMismatch, SingletonCountOutsideProfile, PublicConstraintsUnavailable,
    InvalidArithmetic, Nonunique, Unsatisfiable, UniquenessUnverified, ProofUnavailable,
}

enum class GenerationConfigurationIssue { BoardSize, NumberDomain, DifficultySelection, SingletonConflict, Uncalibrated }

data class GenerationAttempt(
    val outcome: String,
    val timings: GenerationStageTimings,
    val shapes: Map<String, Int>,
    val singletons: Int?,
)

fun interface GeneratedPuzzleAcceptance {
    fun configurationIssue(request: GridGenerationRequest): GenerationConfigurationIssue? = null

    suspend fun evaluate(request: GridGenerationRequest, grid: Grid): GeneratedPuzzleDecision

    suspend fun evaluateMeasured(
        request: GridGenerationRequest,
        grid: Grid,
        timings: GenerationStageTimings?,
    ): GeneratedPuzzleDecision = evaluate(request, grid)
}

class GridCalculationService(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val acceptance: GeneratedPuzzleAcceptance,
    private val currentBudgetMillis: Long = 30_000,
    private val observeAttempt: ((GenerationAttempt) -> Unit)? = null,
    private val calculate: (suspend (GridGenerationRequest) -> Grid)? = null,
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

    fun configurationIssue(request: GridGenerationRequest): GenerationConfigurationIssue? =
        acceptance.configurationIssue(request)

    private suspend fun generateWithinBudget(request: GridGenerationRequest, budgetMillis: Long): Grid? {
        val issue = configurationIssue(request)
        if (issue != null) {
            logger.debug { "Generation configuration unavailable: $issue" }
            observeAttempt?.invoke(GenerationAttempt(issue.name, GenerationStageTimings(), emptyMap(), null))
            return null
        }
        val rejected = mutableMapOf<String, Int>()
        val grid = try {
            withTimeoutOrNull(budgetMillis) {
                val calculator = if (calculate == null) GridCalculatorFactory().createCalculator(request) else null
                var qualifyingCandidates = 0
                // The previous service capped certified candidates at 128. The Classic
                // builder had its own bounded budget for the much cheaper rejected layouts.
                repeat(100_000) {
                    ensureActive()
                    val timings = observeAttempt?.let { GenerationStageTimings() }
                    var outcome = "CanceledOrTimedOut"
                    try {
                        val candidate = calculate?.invoke(request) ?: checkNotNull(calculator).constructCandidate(timings)
                        ensureActive()
                        val decision = acceptance.evaluateMeasured(request, candidate, timings)
                        ensureActive()
                        outcome = decision.name
                        if (decision == GeneratedPuzzleDecision.Accepted) return@withTimeoutOrNull candidate
                        if (decision in exactOrProofRejections) qualifyingCandidates++
                    } catch (failure: CandidateConstructionException) {
                        outcome = failure.reason.name
                    } finally {
                        if (timings != null) {
                            val layout = timings.layout
                            observeAttempt.invoke(
                                GenerationAttempt(
                                    outcome, timings,
                                    layout?.groupingBy { it.type.name }?.eachCount().orEmpty(),
                                    layout?.count { it.type.coordinates.size == 1 },
                                ),
                            )
                        }
                    }
                    rejected[outcome] = rejected.getOrDefault(outcome, 0) + 1
                    if (qualifyingCandidates == 128) return@withTimeoutOrNull null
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
