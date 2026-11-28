package org.piepmeyer.gauguin.game.save

import io.kotest.assertions.assertSoftly
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempfile
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.math.roundToInt

class TestSaveGameAllSupportedVersions :
    FunSpec({
        listOf("1", "2", "3").forEach {
            test("version $it migrates historical revealed cells and writes the canonical field") {
                val resource = checkNotNull(this::class.java.getResource("/org/piepmeyer/gauguin/game/save/savegame_version_$it.yml"))
                val file = tempfile()
                file.writeText(resource.readText().replace("\"cheatedCellNumbers\":[]", "\"cheatedCellNumbers\":[0]"))
                val save = SaveGame(file)

                val grid = save.loadGrid().shouldNotBeNull()
                grid.revealedCellCount shouldBe 1
                grid.getCell(0).isRevealed shouldBe true
                save.loadGrid().shouldNotBeNull().puzzleId shouldBe grid.puzzleId

                save.save(grid)
                val json = file.readText()
                json.contains("\"revealedCellNumbers\":[0]") shouldBe true
                json.contains("\"cheatedCellNumbers\"") shouldBe false
                val restored = save.loadGrid().shouldNotBeNull()
                restored.getCell(0).isRevealed shouldBe true
                restored.puzzleId shouldBe grid.puzzleId
            }

            test("reading saved grid file version $it") {
                val loadedGrid =
                    GridLoaderFromResource(
                        this::class.java
                            .getResource("/org/piepmeyer/gauguin/game/save/savegame_version_$it.yml"),
                        tempfile(),
                    ).loadGrid()

                loadedGrid.shouldNotBeNull()

                loadedGrid.gridSize.width shouldBe 6
                loadedGrid.gridSize.height shouldBe 6

                loadedGrid.cells.first().userValue shouldBe null

                if (it == "2" || it == "3") {
                    assertSoftly {
                        loadedGrid.cells[26].possibles shouldBe listOf(2, 3)
                        loadedGrid.cells[32].userValue shouldBe 6
                        loadedGrid.cells[33].userValue shouldBe null
                        loadedGrid.difficulty.classicalRating!!.roundToInt() shouldBe 29
                        loadedGrid.difficulty.humanDifficulty shouldBe 852
                        loadedGrid.difficulty.solvedViaHumanDifficulty shouldBe true
                    }
                }
            }
        }
    })
