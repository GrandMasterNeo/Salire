package org.piepmeyer.gauguin.game.save

import org.koin.core.annotation.InjectedParam
import org.piepmeyer.gauguin.game.Game
import java.io.File

class CurrentGameSaver(
    private val saveGameDirectory: File,
    @InjectedParam private val game: Game,
    @InjectedParam private val savedGamesService: SavedGamesService,
) {
    fun save() {
        saveWithComment(null)
    }

    @Synchronized
    fun saveWithComment(comment: String?) {
        val grid = game.grid
        if (grid.cages.isEmpty()) return
        grid.description = comment
        if (!savedGamesService.saveGrid(grid, SaveGame.SAVEGAME_AUTO_NAME)) return

        val existingSaveGameNames =
            saveGameDirectory
                .listFiles { _, filename ->
                    filename.startsWith(SaveGame.SAVEGAME_NAME_PREFIX) &&
                        filename.endsWith(
                            SaveGame.SAVEGAME_NAME_SUFFIX,
                        )
                }?.map { it.name } ?: emptyList()

        var filePrefix: String
        var fileIndex = 0

        while (true) {
            filePrefix = SaveGame.SAVEGAME_NAME_PREFIX + fileIndex

            if (existingSaveGameNames.none { it.startsWith(filePrefix) }) {
                break
            }
            fileIndex++
        }

        if (savedGamesService.saveGrid(grid, filePrefix + SaveGame.SAVEGAME_NAME_SUFFIX)) {
            savedGamesService.informSavedGamesChanged()
        }
    }
}
