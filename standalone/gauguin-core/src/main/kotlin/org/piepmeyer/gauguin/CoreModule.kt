package org.piepmeyer.gauguin

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.plus
import org.koin.core.module.Module
import org.koin.dsl.module
import org.piepmeyer.gauguin.calculation.GridCalculationService
import org.piepmeyer.gauguin.difficulty.GameDifficultyRatingService
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.GameLifecycle
import org.piepmeyer.gauguin.game.save.CurrentGameSaver
import org.piepmeyer.gauguin.game.save.SavedGamesService
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.history.HistoryService
import java.io.File

class CoreModule(
    private val filesDir: File,
    initialGrid: Grid,
    private val applicationScope: CoroutineScope,
) {
    private var startupGrid: Grid? = initialGrid

    fun module(): Module =
        module {
            single {
                val grid = checkNotNull(startupGrid)
                Game(
                    grid,
                    InitialGridView(grid),
                    get(),
                    get(),
                ).also { startupGrid = null }
            }
            single {
                GameLifecycle(
                    filesDir,
                    applicationScope + Dispatchers.Main.immediate,
                    get(),
                    get(),
                    get(),
                    get(),
                    get(),
                )
            }
            single { GridCalculationService(acceptance = get()) }
            single {
                SavedGamesService(filesDir)
            }
            single {
                CurrentGameSaver(
                    filesDir,
                    get(),
                    get(),
                )
            }
            single { GameDifficultyRatingService() }
            single { HistoryService() }
        }
}
