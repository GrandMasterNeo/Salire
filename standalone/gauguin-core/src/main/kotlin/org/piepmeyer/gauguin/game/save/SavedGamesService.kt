package org.piepmeyer.gauguin.game.save

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.supervisorScope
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
    private val pendingLoads = mutableMapOf<String, MutableSet<Deferred<Grid?>>>()
    private val deletionListeners = mutableListOf<(String) -> Unit>()

    fun savedGameFiles(): List<File> =
        filesDir
            .listFiles { _: File?, name: String ->
                name.startsWith(SaveGame.SAVEGAME_NAME_PREFIX) &&
                    name.endsWith(SaveGame.SAVEGAME_NAME_SUFFIX)
            }?.toList()
            ?.filterNotNull() ?: emptyList()

    fun saveGrid(grid: Grid, fileName: String): Boolean = synchronized(lock) {
        SaveGame(File(filesDir, fileName)).save(grid).also { saved ->
            if (saved) cancelLoads(fileName)
        }
    }

    suspend fun loadGrid(fileName: String, onLoaded: (Grid) -> Unit): Boolean = supervisorScope {
        val file = File(filesDir, fileName)
        val load = synchronized(lock) {
            if (!file.isFile) return@supervisorScope false
            async(start = CoroutineStart.LAZY) { readGrid(file) }.also {
                pendingLoads.getOrPut(fileName) { mutableSetOf() }.add(it)
            }
        }

        try {
            val grid = try {
                load.await()
            } catch (canceled: CancellationException) {
                ensureActive()
                if (synchronized(lock) { pendingLoads[fileName]?.contains(load) == true }) throw canceled
                return@supervisorScope false
            } ?: return@supervisorScope false
            synchronized(lock) {
                ensureActive()
                if (pendingLoads[fileName]?.contains(load) != true || !file.isFile) return@synchronized false
                onLoaded(grid)
                true
            }
        } finally {
            synchronized(lock) {
                pendingLoads[fileName]?.let { pending ->
                    pending.remove(load)
                    if (pending.isEmpty()) pendingLoads.remove(fileName)
                }
            }
        }
    }

    fun deleteGame(fileName: String): Boolean = synchronized(lock) {
        val gameFile = File(filesDir, fileName)
        val exists = gameFile.exists()
        if (exists && !gameFile.delete()) {
            logger.warn { "The save game file $fileName could not be deleted." }
            return@synchronized false
        }
        cancelLoads(fileName)
        if (exists) deletionListeners.forEach { it(fileName) }
        true
    }

    internal fun addDeletionListener(listener: (String) -> Unit) = synchronized(lock) {
        deletionListeners.add(listener)
    }

    private fun cancelLoads(fileName: String) {
        pendingLoads.remove(fileName)?.forEach { it.cancel() }
    }

    fun countOfSavedGames(): Int = savedGameFiles().count()

    fun informSavedGamesChanged() {
        listeners.forEach { it.savedGamesChanged() }
    }

    fun addSavedGamesListener(listener: SavedGamesListener) {
        listeners += listener
    }
}
