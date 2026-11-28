package org.piepmeyer.gauguin.math

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.engine.spec.tempfile
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import org.piepmeyer.gauguin.calculation.GridCalculationService
import org.piepmeyer.gauguin.calculation.GridPreviewCalculationService
import org.piepmeyer.gauguin.game.save.SaveGame
import org.piepmeyer.gauguin.game.save.SavedGamesService
import org.piepmeyer.gauguin.grid.Grid
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class PuzzleLifecycleTest :
    FunSpec({
        test("saved identity and entries survive resume and deletion removes the selected snapshot") {
            val file = tempdir().resolve("game_0.yml")
            val service = SavedGamesService(file.parentFile)
            val grid = singletonGrid(11)
            grid.getCell(0).userValue = 1
            grid.getCell(1).possibles = setOf(2, 3)
            service.saveGrid(grid, file.name) shouldBe true
            service.loadGrid(file.name) {
                it.puzzleId shouldBe grid.puzzleId
                it.getCell(0).userValue shouldBe 1
                it.getCell(1).possibles shouldBe setOf(2, 3)
            } shouldBe true
            service.deleteGame(file.name) shouldBe true
            service.loadGrid(file.name) { error("Deleted save was published") } shouldBe false
            file.exists() shouldBe false
        }

        test("deleting and recreating the same filename invalidates an outstanding load") {
            withTimeout(5_000) {
                coroutineScope {
                    val file = tempfile()
                    val old = singletonGrid(3)
                    val replacement = singletonGrid(3)
                    val read = CompletableDeferred<Unit>()
                    val release = CompletableDeferred<Unit>()
                    val service = SavedGamesService(file.parentFile) {
                        val snapshot = SaveGame(it).loadGrid()
                        read.complete(Unit)
                        release.await()
                        snapshot
                    }
                    service.saveGrid(old, file.name) shouldBe true
                    val pending = async { service.loadGrid(file.name) { error("Stale save was published") } }
                    read.await()
                    service.deleteGame(file.name) shouldBe true
                    service.saveGrid(replacement, file.name) shouldBe true
                    release.complete(Unit)
                    pending.await() shouldBe false
                    service.loadGrid(file.name) { it.puzzleId shouldBe replacement.puzzleId } shouldBe true
                }
            }
        }

        test("late non-cooperative jobs cannot publish cleared generation and preview state") {
            withTimeout(5_000) {
                coroutineScope {
                    val grid = singletonGrid(3)
                    val current = CompletableDeferred<Continuation<Grid>>()
                    val preview = CompletableDeferred<Continuation<Grid>>()
                    val service = GridCalculationService(grid.variant, mockk(), mockk(), Dispatchers.Unconfined) {
                        suspendCoroutine { current.complete(it) }
                    }
                    val previews = GridPreviewCalculationService(service, this, Dispatchers.Unconfined) {
                        suspendCoroutine { preview.complete(it) }
                    }

                    service.calculateNextGrid(this)
                    val lateNext = current.await()
                    previews.calculateGrid(grid.variant)
                    val latePreview = preview.await()
                    service.stopCalculations()
                    previews.clearGrids()
                    lateNext.resume(grid)
                    latePreview.resume(grid)
                    service.peekNextGrid(grid.variant) shouldBe null
                    previews.getGrid(grid.variant) shouldBe null
                }
            }
        }

        test("a corrupt snapshot remains on disk for recovery") {
            val file = tempfile()
            file.writeText("{\"version\":999}")
            SaveGame(file).loadGrid() shouldBe null
            file.readText() shouldBe "{\"version\":999}"
        }
    })
