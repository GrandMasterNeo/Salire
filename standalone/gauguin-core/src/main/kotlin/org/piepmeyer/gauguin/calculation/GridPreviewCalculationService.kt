package org.piepmeyer.gauguin.calculation

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.grid.Grid

sealed class GridPreviewState(
    val isStillCalculating: Boolean,
) {
    class GridPreviewNoGridAvailableYet : GridPreviewState(false)

    class GridPreviewStillCalculatingWithoutPreview : GridPreviewState(true)

    class GridPreviewUnavailable : GridPreviewState(false)

    class GridPreviewCalculated(
        val grid: Grid,
    ) : GridPreviewState(false)
}

class GridPreviewCalculationService(
    private val calculationService: GridCalculationService,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val debounceMillis: Long = 0,
    private val calculate: suspend (GridGenerationRequest) -> Grid? = calculationService::calculatePreviewGrid,
) {
    private val lock = Any()
    private var generation: Job? = null
    private var generationId = 0L
    private var activeRequest: GridGenerationRequest? = null

    private val mutablePreviewGridState = MutableStateFlow<GridPreviewState>(GridPreviewState.GridPreviewNoGridAvailableYet())
    val previewGridState: StateFlow<GridPreviewState> = mutablePreviewGridState.asStateFlow()

    fun consumeGrid(request: GridGenerationRequest): Grid? = synchronized(lock) {
        val grid = (mutablePreviewGridState.value as? GridPreviewState.GridPreviewCalculated)?.grid
            ?.takeIf { activeRequest == request }
        clearGrids()
        grid
    }

    fun calculateGrid(request: GridGenerationRequest) {
        val id = synchronized(lock) {
            if (activeRequest == request && mutablePreviewGridState.value !is GridPreviewState.GridPreviewUnavailable) return
            clearGrids()
            activeRequest = request
            mutablePreviewGridState.value = GridPreviewState.GridPreviewStillCalculatingWithoutPreview()
            generationId
        }

        // A completed prefetch changes owner once. The two services never retain the same grid.
        val prefetched = calculationService.consumeNextGrid(request)
        val job = synchronized(lock) {
            if (id != generationId) return
            if (prefetched != null) {
                mutablePreviewGridState.value = GridPreviewState.GridPreviewCalculated(prefetched)
                return
            }

            scope.launch(dispatcher, start = CoroutineStart.LAZY) {
                delay(debounceMillis)
                val grid = calculate(request)
                synchronized(lock) {
                    ensureActive()
                    if (id == generationId) {
                        mutablePreviewGridState.value = if (grid != null) {
                            GridPreviewState.GridPreviewCalculated(grid)
                        } else {
                            GridPreviewState.GridPreviewUnavailable()
                        }
                    }
                }
            }.also {
                generation = it
                it.invokeOnCompletion {
                    synchronized(lock) {
                        if (id == generationId) {
                            generation = null
                            if (mutablePreviewGridState.value.isStillCalculating) clearGrids()
                        }
                    }
                }
            }
        }
        job.start()
    }

    fun clearGrids() {
        synchronized(lock) {
            generationId++
            generation?.cancel()
            generation = null
            activeRequest = null
            mutablePreviewGridState.value = GridPreviewState.GridPreviewNoGridAvailableYet()
        }
    }
}
