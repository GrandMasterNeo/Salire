package org.piepmeyer.gauguin.math

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.engine.spec.tempfile
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withTimeout
import org.piepmeyer.gauguin.calculation.GeneratedPuzzleDecision
import org.piepmeyer.gauguin.calculation.GridCalculationService
import org.piepmeyer.gauguin.calculation.GridCalculationState
import org.piepmeyer.gauguin.calculation.GridPreviewCalculationService
import org.piepmeyer.gauguin.calculation.GridPreviewState
import org.piepmeyer.gauguin.creation.GridGenerationBudgetExceeded
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.GameLifecycle
import org.piepmeyer.gauguin.game.save.SaveGame
import org.piepmeyer.gauguin.game.save.SavedGamesService
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.preferences.ApplicationPreferences
import org.piepmeyer.gauguin.preferences.StatisticsManagerWriting
import org.piepmeyer.gauguin.undo.UndoStep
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

        test("deleting and recreating a filename cancels its load and rejects a non-cooperative result") {
            withTimeout(5_000) {
                coroutineScope {
                    val file = tempfile()
                    val old = singletonGrid(3)
                    val replacement = singletonGrid(3)
                    val read = CompletableDeferred<Job>()
                    val release = CompletableDeferred<Continuation<Grid?>>()
                    val service = SavedGamesService(file.parentFile) {
                        val snapshot = SaveGame(it).loadGrid()
                        val job = currentCoroutineContext()[Job]!!
                        if (read.complete(job)) suspendCoroutine { release.complete(it) } else snapshot
                    }
                    service.saveGrid(old, file.name) shouldBe true
                    val pending = async { service.loadGrid(file.name) { error("Stale save was published") } }
                    val readJob = read.await()
                    val finish = release.await()
                    try {
                        service.deleteGame(file.name) shouldBe true
                        readJob.isCancelled shouldBe true
                        service.saveGrid(replacement, file.name) shouldBe true
                    } finally {
                        finish.resume(old)
                    }
                    pending.await() shouldBe false
                    service.loadGrid(file.name) { it.puzzleId shouldBe replacement.puzzleId } shouldBe true
                }
            }
        }

        test("deleting one snapshot cancels its cooperative read and leaves another snapshot's read in flight") {
            withTimeout(5_000) {
                coroutineScope {
                    val directory = tempdir()
                    val selected = "game_0.yml"
                    val sibling = "game_1.yml"
                    val original = singletonGrid(3)
                    val selectedStarted = CompletableDeferred<Unit>()
                    val selectedStopped = CompletableDeferred<Unit>()
                    val siblingStarted = CompletableDeferred<Unit>()
                    val releaseSibling = CompletableDeferred<Unit>()
                    val service = SavedGamesService(directory) { file ->
                        if (file.name == selected) {
                            try {
                                selectedStarted.complete(Unit)
                                awaitCancellation()
                            } finally {
                                selectedStopped.complete(Unit)
                            }
                        } else {
                            siblingStarted.complete(Unit)
                            releaseSibling.await()
                            SaveGame(file).loadGrid()
                        }
                    }

                    service.saveGrid(original, selected) shouldBe true
                    service.saveGrid(original, sibling) shouldBe true
                    val selectedLoad = async { service.loadGrid(selected) { error("Deleted snapshot was published") } }
                    val siblingLoad = async { service.loadGrid(sibling) { it.puzzleId shouldBe original.puzzleId } }
                    selectedStarted.await()
                    siblingStarted.await()
                    service.deleteGame(selected) shouldBe true
                    selectedStopped.await()
                    selectedLoad.await() shouldBe false
                    siblingLoad.isActive shouldBe true
                    releaseSibling.complete(Unit)
                    siblingLoad.await() shouldBe true
                }
            }
        }

        test("late non-cooperative jobs cannot publish cleared generation and preview state") {
            withTimeout(5_000) {
                coroutineScope {
                    val grid = singletonGrid(3)
                    val current = CompletableDeferred<Continuation<Grid>>()
                    val preview = CompletableDeferred<Continuation<Grid>>()
                    val request = GridGenerationRequest(grid.variant)
                    val service = GridCalculationService(Dispatchers.Unconfined, { _, _ -> GeneratedPuzzleDecision.Accepted }) {
                        suspendCoroutine { current.complete(it) }
                    }
                    val previews = GridPreviewCalculationService(service, this, Dispatchers.Unconfined) {
                        suspendCoroutine { preview.complete(it) }
                    }

                    service.calculateNextGrid(request, this)
                    val lateNext = current.await()
                    previews.calculateGrid(request)
                    val latePreview = preview.await()
                    service.stopCalculations()
                    previews.clearGrids()
                    lateNext.resume(grid)
                    latePreview.resume(grid)
                    service.consumeNextGrid(request) shouldBe null
                    previews.consumeGrid(request) shouldBe null
                }
            }
        }

        test("starting and resuming a puzzle clear prefetch and preserve its saved undo and sibling snapshots") {
            withTimeout(5_000) {
                coroutineScope {
                    val directory = tempdir()
                    val old = singletonGrid(3)
                    old.isActive = true
                    val game = Game(old, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
                    val statistics = mockk<StatisticsManagerWriting>(relaxed = true)
                    val preferences = mockk<ApplicationPreferences>(relaxed = true)
                    val prefetched = singletonGrid(3)
                    val calculation = GridCalculationService(Dispatchers.Unconfined, { _, _ -> GeneratedPuzzleDecision.Accepted }) { prefetched }
                    val saves = SavedGamesService(directory)
                    val lifecycle = GameLifecycle(directory, this, game, preferences, calculation, statistics, saves)
                    val request = GridGenerationRequest(old.variant)
                    val firstSnapshot = directory.resolve("game_0.yml")
                    val secondSnapshot = directory.resolve("game_1.yml")
                    val oldCell = old.getCell(0)
                    oldCell.userValue = 1
                    old.undoSteps += UndoStep(oldCell, null, setOf(1, 2), false)

                    try {
                        lifecycle.saveCurrentGame()
                        saves.saveGrid(old, firstSnapshot.name) shouldBe true
                        saves.saveGrid(old, secondSnapshot.name) shouldBe true
                        calculation.calculateNextGrid(request, this)

                        val new = singletonGrid(3)
                        lifecycle.startNewGame(new)
                        calculation.consumeNextGrid(request) shouldBe null
                        game.grid shouldBe new

                        calculation.calculateNextGrid(request, this)
                        lifecycle.loadGame(firstSnapshot) shouldBe true
                        calculation.consumeNextGrid(request) shouldBe null
                        game.grid.puzzleId shouldBe old.puzzleId
                        game.grid.getCell(0).userValue shouldBe 1
                        game.undoOneStep()
                        game.grid.getCell(0).userValue shouldBe null
                        game.grid.getCell(0).possibles shouldBe setOf(1, 2)

                        saves.deleteGame(firstSnapshot.name) shouldBe true
                        secondSnapshot.exists() shouldBe true
                        directory.resolve(SaveGame.SAVEGAME_AUTO_NAME).exists() shouldBe true
                        game.grid.puzzleId shouldBe old.puzzleId
                    } finally {
                        lifecycle.pauseGame()
                    }
                }
            }
        }

        test("a delayed resume cannot supersede a newer new-game action") {
            withTimeout(5_000) {
                coroutineScope {
                    val directory = tempdir()
                    val old = singletonGrid(3)
                    val ready = CompletableDeferred<Continuation<Grid?>>()
                    val saves = SavedGamesService(directory) { suspendCoroutine { ready.complete(it) } }
                    val snapshot = directory.resolve("game_0.yml")
                    saves.saveGrid(old, snapshot.name) shouldBe true
                    val game = Game(old, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
                    val lifecycle = GameLifecycle(directory, this, game, mockk(relaxed = true), mockk(relaxed = true), mockk(), saves)
                    val pending = async { lifecycle.loadGame(snapshot) }
                    val finish = ready.await()
                    try {
                        val new = singletonGrid(3)
                        lifecycle.startNewGame(new)
                        finish.resume(old)
                        runCatching { pending.await() }.isFailure shouldBe true
                        game.grid shouldBe new
                        snapshot.exists() shouldBe true
                    } finally {
                        lifecycle.pauseGame()
                    }
                }
            }
        }

        test("a square preview honors the requested algorithm even when the variant is unchanged") {
            coroutineScope {
                val classic = singletonGrid(3)
                val merged = singletonGrid(3)
                val classicRequest = GridGenerationRequest(classic.variant)
                val mergingRequest = GridGenerationRequest(classic.variant, useMergingAlgorithm = true)
                val calculation = GridCalculationService(Dispatchers.Unconfined, { _, _ -> GeneratedPuzzleDecision.Accepted }) { classic }
                val previews = GridPreviewCalculationService(calculation, this, Dispatchers.Unconfined) {
                    it shouldBe mergingRequest
                    merged
                }

                calculation.calculateNextGrid(classicRequest, this)
                previews.calculateGrid(mergingRequest)
                previews.consumeGrid(mergingRequest) shouldBe merged
                previews.previewGridState.value::class shouldBe GridPreviewState.GridPreviewNoGridAvailableYet::class
                previews.calculateGrid(classicRequest)
                calculation.consumeNextGrid(classicRequest) shouldBe null
                previews.consumeGrid(classicRequest) shouldBe classic
            }
        }

        test("an exhausted request preserves the active puzzle and applies the verified result only on retry") {
            withTimeout(5_000) {
                coroutineScope {
                    val old = singletonGrid(3)
                    val wrongTier = singletonGrid(3)
                    val verified = singletonGrid(3)
                    val game = Game(old, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
                    val statistics = mockk<StatisticsManagerWriting>(relaxed = true)
                    var attempts = 0
                    val service = GridCalculationService(Dispatchers.Unconfined, { _, candidate ->
                        if (candidate === verified) GeneratedPuzzleDecision.Accepted else GeneratedPuzzleDecision.DifficultyMismatch
                    }) {
                        when (++attempts) {
                            1 -> throw GridGenerationBudgetExceeded("Test exhausted")
                            2 -> wrongTier
                            else -> verified
                        }
                    }
                    val lifecycle = GameLifecycle(tempdir(), this, game, mockk(relaxed = true), service, statistics)
                    try {
                        lifecycle.startNewCalculatedGame(null, GridGenerationRequest(old.variant))
                        service.currentGridState.first { it == GridCalculationState.UNAVAILABLE }
                        game.grid shouldBe old
                        lifecycle.deliveredPuzzleId.value shouldBe null
                        verify(exactly = 0) { statistics.endCurrentGame(any()) }

                        lifecycle.retryNewGame()
                        game.gridState.first { it === verified }
                        verify(exactly = 1) { statistics.endCurrentGame(old) }
                    } finally {
                        lifecycle.cancelNewGame()
                        lifecycle.pauseGame()
                    }
                }
            }
        }

        test("a canceled new-game request cannot replace the active puzzle or end its statistics") {
            withTimeout(5_000) {
                coroutineScope {
                    val old = singletonGrid(3)
                    val game = Game(old, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
                    val statistics = mockk<StatisticsManagerWriting>(relaxed = true)
                    val started = CompletableDeferred<Continuation<Grid>>()
                    val service = GridCalculationService(Dispatchers.Unconfined, { _, _ -> GeneratedPuzzleDecision.Accepted }) {
                        suspendCoroutine { started.complete(it) }
                    }
                    val lifecycle = GameLifecycle(tempdir(), this, game, mockk(relaxed = true), service, statistics)
                    lifecycle.startNewCalculatedGame(null, GridGenerationRequest(old.variant))
                    val completion = started.await()
                    lifecycle.cancelNewGame()
                    completion.resume(singletonGrid(3))

                    service.currentGridState.value shouldBe GridCalculationState.CALCULATED
                    game.grid shouldBe old
                    lifecycle.deliveredPuzzleId.value shouldBe null
                    verify(exactly = 0) { statistics.endCurrentGame(any()) }
                }
            }
        }

        test("a stale preview and a mismatched generated candidate cannot replace the current puzzle") {
            withTimeout(5_000) {
                coroutineScope {
                    val previous = singletonGrid(3)
                    val stalePreview = singletonGrid(5)
                    val matching = singletonGrid(8)
                    val game = Game(previous, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
                    val statistics = mockk<StatisticsManagerWriting>(relaxed = true)
                    val generationStarted = CompletableDeferred<Unit>()
                    val allowPublication = CompletableDeferred<Unit>()
                    val request = GridGenerationRequest(matching.variant)
                    var attempts = 0
                    val service = GridCalculationService(Dispatchers.Unconfined, { actual, grid ->
                        actual shouldBe request
                        grid shouldBe matching
                        GeneratedPuzzleDecision.Accepted
                    }) {
                        if (++attempts == 1) {
                            generationStarted.complete(Unit)
                            allowPublication.await()
                            stalePreview
                        } else matching
                    }
                    val lifecycle = GameLifecycle(tempdir(), this, game, mockk(relaxed = true), service, statistics)
                    try {
                        lifecycle.startNewCalculatedGame(stalePreview, request)
                        generationStarted.await()
                        lifecycle.requestedGeneration shouldBe request
                        game.grid shouldBe previous
                        verify(exactly = 0) { statistics.endCurrentGame(any()) }
                        allowPublication.complete(Unit)
                        game.gridState.first { it === matching }
                        lifecycle.requestedGeneration shouldBe null
                        lifecycle.deliveredPuzzleId.first { it != null } shouldBe matching.puzzleId
                        lifecycle.acknowledgeDelivery(matching.puzzleId)
                        lifecycle.deliveredPuzzleId.value shouldBe null
                        verify(exactly = 1) { statistics.endCurrentGame(previous) }
                    } finally {
                        lifecycle.cancelNewGame()
                        lifecycle.pauseGame()
                    }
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
