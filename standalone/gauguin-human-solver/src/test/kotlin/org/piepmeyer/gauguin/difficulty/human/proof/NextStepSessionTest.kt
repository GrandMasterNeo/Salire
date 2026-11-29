package org.piepmeyer.gauguin.difficulty.human.proof

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.piepmeyer.gauguin.calculation.GeneratedPuzzleDecision
import org.piepmeyer.gauguin.calculation.GridCalculationService
import org.piepmeyer.gauguin.creation.RandomCageGridCalculator
import org.piepmeyer.gauguin.creation.SeedRandomizerMock
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.difficulty.GameDifficultyRatingService
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.game.GameLifecycle
import org.piepmeyer.gauguin.game.save.SaveGame
import org.piepmeyer.gauguin.game.save.SavedGamesService
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.proof.DeductionLimits
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import org.piepmeyer.gauguin.options.DifficultySetting
import org.piepmeyer.gauguin.options.DigitSetting
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant
import org.piepmeyer.gauguin.preferences.ApplicationPreferences
import org.piepmeyer.gauguin.preferences.StatisticsManagerWriting
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.time.measureTimedValue

class NextStepSessionTest : FunSpec({
    test("guidance, reasoning and outcome require separate consent and leave the board unchanged") {
        val game = activeGame(assistanceGrid(given = 1))
        val before = game.state()
        val session = NextStepSession(game)
        val offer = session.request(game.deductionRevision.value) as NextStepPreview.Ready
        offer.assumesEntries shouldBe false

        session.revealOutcome(offer) shouldBe null
        session.explain(offer) shouldBe true
        session.explain(offer) shouldBe false
        game.state() shouldBe before

        val outcome = checkNotNull(session.revealOutcome(offer))
        session.revealOutcome(offer) shouldBe null
        game.state() shouldBe before

        session.cancel()
        session.authorize(outcome) shouldBe false
        game.state() shouldBe before
    }

    test("an edit before outcome disclosure invalidates the pending step") {
        val game = activeGame(assistanceGrid(given = 1))
        val session = NextStepSession(game)
        val offer = session.request(game.deductionRevision.value) as NextStepPreview.Ready
        session.explain(offer) shouldBe true
        game.grid.cells[1].possibles = setOf(2, 3)
        session.revealOutcome(offer) shouldBe null
        game.grid.cells[0].userValue shouldBe null
    }

    test("preview and decline leave entries, notes, history and statistics untouched") {
        val stats = mockk<StatisticsManagerWriting>(relaxed = true)
        val game = activeGame(assistanceGrid(given = 1), stats)
        val session = NextStepSession(game)
        val before = game.state()
        val offered = session.ready(game)
        offered.deduction.effect shouldBe NextStepEffect.Place(0, 1)
        game.state() shouldBe before
        game.canUndo() shouldBe false
        session.cancel()
        session.authorize(offered) shouldBe false
        game.state() shouldBe before
        verify(exactly = 0) { stats.puzzleStartedToBePlayed() }
    }

    test("one authorized placement preserves every pencil mark and consumes the authorization") {
        val game = activeGame(assistanceGrid(given = 1))
        game.grid.cells[0].possibles = setOf(2)
        game.grid.cells[1].possibles = setOf(1, 4)
        val before = game.state()
        val session = NextStepSession(game)
        val offered = session.ready(game)

        session.authorize(offered) shouldBe true
        session.authorize(offered) shouldBe false
        game.state() shouldBe (before.first.toMutableList().apply { this[0] = 1 } to before.second)
        game.grid.revealedCellCount shouldBe 0
        game.grid.undoSteps.size shouldBe 1
        game.grid.hasCellsWithSinglePossibles() shouldBe false
        game.enterFastFinishingMode()
        game.cellClicked(game.grid.cells[0])
        game.grid.cells[0].userValue shouldBe 1

        val after = game.state()
        game.undoOneStep()
        game.state() shouldBe before
        game.redoOneStep()
        game.state() shouldBe after
        game.undoOneStep()
        game.selectCell(game.grid.cells[5])
        game.enterPossibleNumber(3)
        game.undoManager.redoPossible() shouldBe false
    }

    test("a cage rule excluding multiple digits applies only one existing pencil exclusion") {
        val grid = assistanceGrid(sumFirstPair = true)
        val game = activeGame(grid)
        grid.cells[0].possibles = setOf(2, 3, 4)
        grid.cells[1].possibles = setOf(2, 4)
        val before = game.state()
        val session = NextStepSession(game)
        val offered = session.ready(game)
        offered.deduction.effect shouldBe NextStepEffect.Exclude(0, setOf(2))
        session.authorize(offered) shouldBe true
        game.state() shouldBe (before.first to before.second.toMutableList().apply { this[0] = setOf(3, 4) })

        val after = game.state()
        game.undoOneStep()
        game.state() shouldBe before
        game.redoOneStep()
        game.state() shouldBe after
    }

    test("entries are conditional premises and pencil marks are never premises") {
        val grid = assistanceGrid()
        val game = activeGame(grid)
        game.enterNumber(3, grid.cells[0])
        grid.cells[1].possibles = setOf(3, 4)
        grid.cells[9].possibles = setOf(2)
        val session = NextStepSession(game)
        val offered = session.ready(game)
        offered.deduction.assumedEntries shouldBe mapOf(0 to 3)
        offered.deduction.effect shouldBe NextStepEffect.Exclude(1, setOf(3))
        session.authorize(offered) shouldBe true
        grid.cells[0].userValue shouldBe 3
        grid.cells[9].possibles shouldBe setOf(2)
    }

    test("a poisoned legacy answer in a save cannot guide the deduction or count as Reveal Cell") {
        val file = tempdir().resolve("game_0.yml")
        val save = SaveGame(file)
        save.save(assistanceGrid(given = 1)) shouldBe true
        val original = Json.parseToJsonElement(file.readText()).jsonObject
        val corrupted = original.getValue("cells").jsonArray.map { cell ->
            JsonObject(cell.jsonObject + ("value" to JsonPrimitive(4)))
        }
        file.writeText(JsonObject(original + ("cells" to JsonArray(corrupted))).toString())
        val game = activeGame(checkNotNull(save.loadGrid()))
        val session = NextStepSession(game)
        val preview = session.ready(game)
        preview.deduction.effect shouldBe NextStepEffect.Place(0, 1)
        session.authorize(preview) shouldBe true
        game.grid.cells[0].userValue shouldBe 1
        game.grid.revealedCellCount shouldBe 0
    }

    test("ordinary grouped peer-pencil edits still undo and redo as a single history step") {
        val grid = assistanceGrid()
        val game = activeGame(grid)
        grid.cells[0].possibles = setOf(1, 3)
        grid.cells[1].possibles = setOf(1, 2)
        grid.cells[4].possibles = setOf(1, 4)
        val before = game.state()
        game.enterNumber(1, grid.cells[0])
        val after = game.state()
        after.second[1] shouldBe setOf(2)
        after.second[4] shouldBe setOf(4)
        game.undoOneStep()
        game.state() shouldBe before
        game.redoOneStep()
        game.state() shouldBe after
        game.undoOneStep()
        game.state() shouldBe before
    }

    test("wrong local entries, an ordinary stall and a work limit have distinct nonmutating outcomes") {
        val grid = assistanceGrid(given = 1)
        val game = activeGame(grid)
        game.enterNumber(2, grid.cells[0])
        val before = game.state()
        val session = NextStepSession(game)
        val contradiction = session.request(game.deductionRevision.value) as NextStepPreview.Unavailable
        contradiction.result.status shouldBe DeductionStatus.Contradictory
        contradiction.result.limitReached shouldBe false
        game.state() shouldBe before

        game.useGrid(assistanceGrid())
        val stalled = session.request(game.deductionRevision.value) as NextStepPreview.Unavailable
        stalled.result.status shouldBe DeductionStatus.Stalled
        stalled.result.limitReached shouldBe false
        val limitedSession = NextStepSession(game) { puzzle, state ->
            SolveNextStep().propose(puzzle, state, DeductionLimits(maxWork = 0))
        }
        val limited = limitedSession.request(game.deductionRevision.value) as NextStepPreview.Unavailable
        limited.result.status shouldBe DeductionStatus.Inconclusive
        limited.result.limitReached shouldBe true
        val zeroOrigin = assistanceGrid(options = GameOptionsVariant.createClassic(DigitSetting.FIRST_DIGIT_ZERO))
        game.useGrid(zeroOrigin)
        val unsupported = session.request(game.deductionRevision.value) as NextStepPreview.Unavailable
        unsupported.result.status shouldBe DeductionStatus.Inconclusive
        unsupported.result.limitReached shouldBe false
    }

    test("freshness rejects changed notes, digest, and edits reverted before authorization") {
        val grid = assistanceGrid(given = 1)
        val game = activeGame(grid)
        val session = NextStepSession(game)
        val notePreview = session.ready(game)
        grid.cells[6].possibles = setOf(2)
        session.authorize(notePreview) shouldBe false

        val digestPreview = session.ready(game)
        grid.cages[0].result = 2
        session.authorize(digestPreview) shouldBe false

        val revisionPreview = session.ready(game)
        val before = game.state()
        game.enterNumber(3, grid.cells[5])
        game.undoOneStep()
        game.state() shouldBe before
        session.authorize(revisionPreview) shouldBe false
        session.authorize(session.ready(game)) shouldBe true
    }

    test("late results after replacement and explicit cancellation never authorize an edit") {
        withTimeout(5_000) {
            coroutineScope {
                val game = activeGame(assistanceGrid(given = 1))
                val computing = CompletableDeferred<Continuation<Unit>>()
                val cached = CompletableDeferred<NextStepResult>()
                val session = NextStepSession(game) { puzzle, state ->
                    val result = SolveNextStep().propose(puzzle, state)
                    cached.complete(result)
                    suspendCoroutine { computing.complete(it) }
                    result
                }
                val pending = async { session.request(game.deductionRevision.value) }
                val release = computing.await()
                val next = assistanceGrid(given = 2)
                game.useGrid(next)
                release.resume(Unit)
                pending.await() shouldBe NextStepPreview.StateChanged
                game.state().first.all { it == null } shouldBe true

                val cancellation = CompletableDeferred<Continuation<Unit>>()
                val canceledSession = NextStepSession(game) { _, _ ->
                    suspendCoroutine { cancellation.complete(it) }
                    cached.await()
                }
                val second = async { canceledSession.request(game.deductionRevision.value) }
                val finish = cancellation.await()
                canceledSession.cancel()
                finish.resume(Unit)
                second.join()
                second.isCancelled shouldBe true
                val fresh = NextStepSession(game)
                fresh.ready(game).deduction.effect shouldBe NextStepEffect.Place(0, 2)
                game.state().first.all { it == null } shouldBe true
            }
        }
    }

    test("named-save resume preserves the edit, and deletion invalidates only the matching snapshot") {
        val directory = tempdir()
        val game = activeGame(assistanceGrid(given = 1))
        val saves = SavedGamesService(directory)
        val selected = directory.resolve("game_0.yml")
        val sibling = directory.resolve("game_1.yml")
        val preferences = mockk<ApplicationPreferences>(relaxed = true)
        val stats = mockk<StatisticsManagerWriting>(relaxed = true)
        val calculation = GridCalculationService(acceptance = { _, _ -> GeneratedPuzzleDecision.Accepted })
        coroutineScope {
            val lifecycle = GameLifecycle(directory, this, game, preferences, calculation, stats, saves)
            try {
                val session = NextStepSession(game)
                session.authorize(session.ready(game)) shouldBe true
                game.grid.cells[1].possibles = setOf(2, 4)
                saves.saveGrid(game.grid, selected.name) shouldBe true
                saves.saveGrid(game.grid, sibling.name) shouldBe true
                lifecycle.loadGame(selected) shouldBe true
                game.grid.cells[0].userValue shouldBe 1
                game.grid.cells[1].possibles shouldBe setOf(2, 4)
                game.undoOneStep()
                val preview = session.ready(game)
                val revision = game.deductionRevision.value
                saves.deleteGame(sibling.name) shouldBe true
                game.deductionRevision.value shouldBe revision
                saves.saveGrid(game.grid, sibling.name) shouldBe true
                saves.deleteGame(selected.name) shouldBe true
                session.authorize(preview) shouldBe false
                game.grid.cells[0].userValue shouldBe null
                sibling.exists() shouldBe true
            } finally {
                lifecycle.pauseGame()
            }
        }
    }

    test("the last deduction can be undone on a resumed solved board without double-counting completion") {
        val grid = assistanceGrid(allGivens = true)
        val stats = mockk<StatisticsManagerWriting>(relaxed = true)
        val game = activeGame(grid, stats)
        grid.cells.drop(1).forEach { it.userValue = (it.row + it.column) % grid.gridSize.width + 1 }
        val session = NextStepSession(game)
        session.authorize(session.ready(game)) shouldBe true
        game.grid.isSolved() shouldBe true
        game.grid.isActive shouldBe false
        game.canUndo() shouldBe true
        val save = SaveGame(tempdir().resolve("solved.json"))
        save.save(grid) shouldBe true
        game.useGrid(checkNotNull(save.loadGrid()))
        game.canUndo() shouldBe true
        game.undoOneStep()
        game.grid.isActive shouldBe true
        game.grid.isSolved() shouldBe false
        game.redoOneStep()
        game.grid.isSolved() shouldBe true
        game.grid.revealedCellCount shouldBe 0
        verify(exactly = 1) { stats.gridSolvedByEnteringNumber(any()) }
    }

    test("a normally generated 11x11 supports one verified gameplay edit and resume") {
        startKoin { modules(module { single { GameDifficultyRatingService() } }) }
        try {
            val options = GameOptionsVariant.createClassic().copy(difficultiesSetting = setOf(DifficultySetting.DISCOVERY))
            val variant = GameVariant(GridSize(11, 11), options)
            val (grid, generation) = measureTimedValue {
                withTimeout(15_000) { RandomCageGridCalculator(variant, SeedRandomizerMock(1)).calculate() }
            }
            grid.isActive = true
            val game = activeGame(grid)
            val session = NextStepSession(game)
            val (preview, search) = measureTimedValue { session.ready(game) }
            val before = game.state()
            val (applied, applying) = measureTimedValue { session.authorize(preview) }
            applied shouldBe true
            val after = game.state()
            grid.cells.indices.count { before.first[it] != after.first[it] || before.second[it] != after.second[it] } shouldBe 1
            val file = tempdir().resolve("game_0.yml")
            val save = SaveGame(file)
            save.save(grid) shouldBe true
            game.useGrid(checkNotNull(save.loadGrid()))
            game.state() shouldBe after
            game.undoOneStep()
            game.state() shouldBe before
            println(
                "PHASE3 size=11x11 tier=Discovery seed=1 generationMs=${generation.inWholeMilliseconds}" +
                    " previewMs=${search.inWholeMilliseconds} authorizationMicros=${applying.inWholeMicroseconds}" +
                    " saveBytes=${file.length()} rule=${preview.deduction.strategyId}",
            )
        } finally {
            stopKoin()
        }
    }
})

private fun activeGame(
    grid: Grid,
    statistics: StatisticsManagerWriting = mockk(relaxed = true),
): Game = Game(
    grid, mockk(relaxed = true), statistics,
    mockk { every { removePencils() } returns true },
)

private fun Game.state() = grid.cells.map { it.userValue } to grid.cells.map { it.possibles }

private suspend fun NextStepSession.ready(game: Game): NextStepOutcome {
    val offer = request(game.deductionRevision.value) as NextStepPreview.Ready
    explain(offer) shouldBe true
    return checkNotNull(revealOutcome(offer))
}

private fun assistanceGrid(
    given: Int? = null,
    allGivens: Boolean = false,
    sumFirstPair: Boolean = false,
    options: GameOptionsVariant = GameOptionsVariant.createClassic(),
): Grid {
    val size = 4
    val grid = Grid(GameVariant(GridSize(size, size), options))
    grid.isActive = true
    if (sumFirstPair) {
        val cage = GridCage(0, true, GridCageAction.ACTION_ADD, GridCageType.DOUBLE_HORIZONTAL)
        cage.result = 4
        grid.cells.take(2).forEach(cage::addCell)
        grid.addCage(cage)
    }
    grid.cells.drop(if (sumFirstPair) 2 else 0).forEach { cell ->
        val fixed = allGivens || cell.cellNumber == 0 && given != null
        val action = if (fixed) GridCageAction.ACTION_NONE else GridCageAction.ACTION_SINGLE_ALL_POSSIBLES
        val cage = GridCage(cell.cellNumber, true, action, GridCageType.SINGLE)
        cage.result = if (allGivens) (cell.row + cell.column) % size + 1 else given ?: 0
        cage.addCell(cell)
        grid.addCage(cage)
    }
    checkNotNull(PublicPuzzle.fromGrid(grid))
    return grid
}
