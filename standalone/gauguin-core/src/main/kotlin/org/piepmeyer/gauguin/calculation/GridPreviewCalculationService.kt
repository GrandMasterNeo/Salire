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
import org.piepmeyer.gauguin.creation.GridCalculatorFactory
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.options.GameVariant

sealed class GridPreviewState(
    val isStillCalculating: Boolean,
) {
    class GridPreviewNoGridAvailableYet : GridPreviewState(false)

    class GridPreviewStillCalculatingWithoutPreview : GridPreviewState(true)

    class GridPreviewCalculated(
        val grid: Grid,
    ) : GridPreviewState(false)
}

class GridPreviewCalculationService(
    private val calculationService: GridCalculationService,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val calculate: suspend (GameVariant) -> Grid = { GridCalculatorFactory().createCalculator(it).calculate() },
) {
    private val lock = Any()
    private var generation: Job? = null
    private var request = 0L

    private val mutablePreviewGridState = MutableStateFlow<GridPreviewState>(GridPreviewState.GridPreviewNoGridAvailableYet())
    val previewGridState: StateFlow<GridPreviewState> = mutablePreviewGridState.asStateFlow()

    fun getGrid(variant: GameVariant): Grid? = synchronized(lock) {
        (mutablePreviewGridState.value as? GridPreviewState.GridPreviewCalculated)?.grid?.takeIf { it.variant == variant }
    }

    fun calculateGrid(variant: GameVariant) {
        // Take the prefetch snapshot outside the preview lock.
        val prefetched = calculationService.peekNextGrid(variant)
        synchronized(lock) {
            if (getGrid(variant) != null) return
            clearGrids()
            if (prefetched != null) {
                mutablePreviewGridState.value = GridPreviewState.GridPreviewCalculated(prefetched)
                return
            }

            val current = request
            mutablePreviewGridState.value = GridPreviewState.GridPreviewStillCalculatingWithoutPreview()
            generation = scope.launch(dispatcher) {
                try {
                    val grid = calculate(variant)
                    synchronized(lock) {
                        ensureActive()
                        if (request == current) mutablePreviewGridState.value = GridPreviewState.GridPreviewCalculated(grid)
                    }
                } finally {
                    synchronized(lock) {
                        if (request == current && mutablePreviewGridState.value.isStillCalculating) {
                            mutablePreviewGridState.value = GridPreviewState.GridPreviewNoGridAvailableYet()
                        }
                    }
                }
            }
        }
    }

    fun clearGrids() {
        synchronized(lock) {
            request++
            generation?.cancel()
            generation = null
            mutablePreviewGridState.value = GridPreviewState.GridPreviewNoGridAvailableYet()
        }
    }
}
