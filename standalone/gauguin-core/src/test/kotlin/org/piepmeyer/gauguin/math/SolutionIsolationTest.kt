package org.piepmeyer.gauguin.math

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.piepmeyer.gauguin.creation.DifficultyAwareGridCreator
import org.piepmeyer.gauguin.difficulty.GameDifficultyRatingService
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.RevealCellResult
import org.piepmeyer.gauguin.game.save.SaveGame
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCell
import org.piepmeyer.gauguin.options.DifficultySetting
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class SolutionIsolationTest :
    FunSpec({
        test("the gameplay cell and grid copy have no stored-answer or whole-board completion API") {
            val cellMethods = GridCell::class.java.declaredMethods.map { it.name }
            cellMethods.intersect(setOf("getValue", "setValue", "isUserValueCorrect")) shouldBe emptySet()
            GridCell::class.java.declaredFields.any { it.name == "value" } shouldBe false
            val copy = Grid::class.java.declaredMethods.single { it.name == "copyWithEmptyUserValues" }
            copy.parameterCount shouldBe 0
            Game::class.java.declaredMethods.any { it.name.startsWith("solveVia") } shouldBe false

            val grid = singletonGrid(3)
            grid.getCell(0).userValue = 3
            grid.getCell(0).possibles = setOf(2)
            val working = grid.copyWithEmptyUserValues()
            working.cells.all { it.userValue == null && it.possibles.isEmpty() } shouldBe true
            working.isCompleteAssignment(listOf(1, 2, 3, 2, 3, 1, 3, 1, 2)) shouldBe true
        }

        test("a corrupt legacy answer is discarded and confirmed reveal uses an independent unique solution") {
            val file = tempdir().resolve("game_0.yml")
            val grid = singletonGrid(3)
            grid.isActive = true
            grid.selectedCell = grid.getCell(0)
            grid.getCell(1).possibles = setOf(1, 2)
            SaveGame(file).save(grid) shouldBe true

            val saved = Json.parseToJsonElement(file.readText()).jsonObject
            val cells = saved.getValue("cells").jsonArray.mapIndexed { index, element ->
                val corrupt = if (index % 2 == 0) JsonPrimitive(999) else JsonPrimitive("invalid legacy answer")
                JsonObject(element.jsonObject + ("value" to corrupt))
            }
            file.writeText(JsonObject(saved + ("cells" to JsonArray(cells))).toString())

            val restored = checkNotNull(SaveGame(file).loadGrid())
            val game = newGame(restored)
            game.revealCell(restored.getCell(0)) shouldBe RevealCellResult.Revealed
            restored.cells.map { it.userValue } shouldBe (listOf(1) + List(8) { null })
            restored.getCell(1).possibles shouldBe setOf(1, 2)
            restored.revealedCellCount shouldBe 1
            game.revealCell(restored.getCell(0)) shouldBe RevealCellResult.Unchanged

            SaveGame(file).save(restored) shouldBe true
            Json.parseToJsonElement(file.readText()).jsonObject.getValue("cells").jsonArray
                .any { "value" in it.jsonObject } shouldBe false
        }

        test("reveal with an unsatisfiable public puzzle leaves player state untouched") {
            val grid = singletonGrid(3)
            grid.cages[1].result = 1
            grid.isActive = true
            val cell = grid.getCell(0)
            grid.selectedCell = cell
            cell.possibles = setOf(2, 3)
            newGame(grid).revealCell(cell) shouldBe RevealCellResult.Unavailable
            cell.userValue shouldBe null
            cell.possibles shouldBe setOf(2, 3)
            grid.revealedCellCount shouldBe 0
            grid.undoSteps.size shouldBe 0
        }

        test("singleton initialization cannot automatically complete a board") {
            val grid = singletonGrid(3)
            grid.isActive = true
            val game = newGame(grid)
            game.fillSingleCagesInNewGrid()
            grid.cells.all { it.userValue == null } shouldBe true
            grid.isSolved() shouldBe false
        }

        test("a non-cooperative reveal cannot publish after changing the active puzzle") {
            withTimeout(5_000) {
                coroutineScope {
                    val old = singletonGrid(3)
                    old.isActive = true
                    old.selectedCell = old.getCell(0)
                    val new = singletonGrid(3)
                    new.isActive = true
                    val verifiedValue = PuzzleVerifier().revealValue(checkNotNull(PublicPuzzle.fromGrid(old)), 0)
                    val delayed = CompletableDeferred<Continuation<Int?>>()
                    val game = newGame(old)
                    val result = async {
                        game.revealCell(old.getCell(0)) { _, _ -> suspendCoroutine { delayed.complete(it) } }
                    }
                    val finish = delayed.await()
                    game.useGrid(new)
                    finish.resume(verifiedValue)
                    runCatching { result.await() }.isFailure shouldBe true
                    old.cells.all { it.userValue == null } shouldBe true
                    new.cells.all { it.userValue == null } shouldBe true
                    game.grid shouldBe new
                }
            }
        }

        test("preliminary difficulty scoring is unchanged by player entries and notes") {
            val grid = singletonGrid(3)
            val working = grid.copyWithEmptyUserValues()
            val rating = GameDifficultyRatingService()
            rating.isSupported(grid.variant) shouldBe true
            grid.cells.forEach {
                it.userValue = 3
                it.possibles = setOf(3)
            }

            val tier = checkNotNull(rating.difficultyOfGrid(working))
            val selected = grid.variant.copy(options = grid.options.copy(difficultiesSetting = setOf(tier)))
            val otherTier = DifficultySetting.entries.first { it != tier }
            val rejected = grid.variant.copy(options = grid.options.copy(difficultiesSetting = setOf(otherTier)))
            val acceptingGate = DifficultyAwareGridCreator(selected)
            val rejectingGate = DifficultyAwareGridCreator(rejected)
            acceptingGate.isWantedDifficulty(grid) { rating } shouldBe true
            acceptingGate.isWantedDifficulty(working) { rating } shouldBe true
            rejectingGate.isWantedDifficulty(grid) { rating } shouldBe false
            rejectingGate.isWantedDifficulty(working) { rating } shouldBe false
            grid.difficulty.classicalRating shouldBe working.difficulty.classicalRating
            grid.difficulty.solvedViaHumanDifficulty shouldBe null
        }
    })

private fun newGame(grid: Grid): Game = Game(grid, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
