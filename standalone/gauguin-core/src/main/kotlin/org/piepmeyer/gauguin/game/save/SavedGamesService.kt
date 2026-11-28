package org.piepmeyer.gauguin.game.save

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.koin.core.component.KoinComponent
import org.piepmeyer.gauguin.grid.Grid
import java.io.File

private val logger = KotlinLogging.logger {}

class SavedGamesService(
    private val filesDir: File,
    private val readGrid: suspend (File) -> Grid? = { SaveGame(it).loadGrid() },
) : KoinComponent {
    private var listeners = mutableListOf<SavedGamesListener>()
    private val lock = Any()
    private val pendingLoads = mutableMapOf<String, MutableSet<Any>>()

    fun savedGameFiles(): List<File> =
        filesDir
            .listFiles { _: File?, name: String ->
                name.startsWith(SaveGame.SAVEGAME_NAME_PREFIX) &&
                    name.endsWith(SaveGame.SAVEGAME_NAME_SUFFIX)
            }?.toList()
            ?.filterNotNull() ?: emptyList()

    fun saveGrid(grid: Grid, fileName: String): Boolean = synchronized(lock) {
        SaveGame(File(filesDir, fileName)).save(grid).also { saved ->
            if (saved) pendingLoads.remove(fileName)
        }
    }

    suspend fun loadGrid(fileName: String, onLoaded: (Grid) -> Unit): Boolean {
        val file = File(filesDir, fileName)
        val token = Any()
        synchronized(lock) {
            if (!file.isFile) return false
            pendingLoads.getOrPut(fileName) { mutableSetOf() }.add(token)
        }

        try {
            val grid = readGrid(file) ?: return false
            val context = currentCoroutineContext()
            return synchronized(lock) {
                context.ensureActive()
                if (pendingLoads[fileName]?.contains(token) != true || !file.isFile) return@synchronized false
                onLoaded(grid)
                true
            }
        } finally {
            synchronized(lock) {
                pendingLoads[fileName]?.let { pending ->
                    pending.remove(token)
                    if (pending.isEmpty()) pendingLoads.remove(fileName)
                }
            }
        }
    }

    fun deleteGame(fileName: String): Boolean = synchronized(lock) {
        val gameFile = File(filesDir, fileName)
        if (gameFile.exists() && !gameFile.delete()) {
            logger.warn { "The save game file $fileName could not be deleted." }
            return@synchronized false
        }
        pendingLoads.remove(fileName)
        true
    }

    fun countOfSavedGames(): Int = savedGameFiles().count()

    fun informSavedGamesChanged() {
        listeners.forEach { it.savedGamesChanged() }
    }

    fun addSavedGamesListener(listener: SavedGamesListener) {
        listeners += listener
    }
}
