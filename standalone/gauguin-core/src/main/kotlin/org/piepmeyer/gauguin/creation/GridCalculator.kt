package org.piepmeyer.gauguin.creation

import org.piepmeyer.gauguin.grid.Grid

class GridGenerationBudgetExceeded(message: String) : IllegalStateException(message)

fun interface GridCalculator {
    suspend fun calculate(): Grid
}
