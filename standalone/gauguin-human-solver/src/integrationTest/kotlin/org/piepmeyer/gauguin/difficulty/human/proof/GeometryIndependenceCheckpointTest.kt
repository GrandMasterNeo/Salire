package org.piepmeyer.gauguin.difficulty.human.proof

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.piepmeyer.gauguin.calculation.GenerationAttempt
import org.piepmeyer.gauguin.calculation.GenerationConfigurationIssue
import org.piepmeyer.gauguin.calculation.GridCalculationService
import org.piepmeyer.gauguin.calculation.GridCalculationState
import org.piepmeyer.gauguin.creation.CandidateConstructionException
import org.piepmeyer.gauguin.creation.GenerationStageTimings
import org.piepmeyer.gauguin.creation.GridCalculatorFactory
import org.piepmeyer.gauguin.creation.GridCreationViaMergeModule
import org.piepmeyer.gauguin.creation.GridGenerationRequest
import org.piepmeyer.gauguin.creation.GridRandomizer
import org.piepmeyer.gauguin.creation.RandomPossibleDigitsShuffler
import org.piepmeyer.gauguin.creation.SeededGenerationRandomizer
import org.piepmeyer.gauguin.creation.cage.CageRepertoire
import org.piepmeyer.gauguin.creation.cage.GridCageCreator
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.creation.cage.incorporateCageArithmetic
import org.piepmeyer.gauguin.difficulty.GameDifficultyRatingService
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.PuzzleVerification
import org.piepmeyer.gauguin.math.PuzzleVerifier
import org.piepmeyer.gauguin.math.proof.DeductionStatus
import org.piepmeyer.gauguin.options.DifficultySetting
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant
import org.piepmeyer.gauguin.options.GridCageOperation
import org.piepmeyer.gauguin.options.SingleCageUsage
import java.lang.management.ManagementFactory
import java.lang.management.MemoryType
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes
import kotlin.time.measureTime

class GeometryIndependenceCheckpointTest : FunSpec({
    val ratings = GameDifficultyRatingService()
    val acceptance = VerifiedGenerationAcceptance(ratings)
    val factory = GridCalculatorFactory()

    beforeSpec {
        startKoin { modules(GridCreationViaMergeModule().module(), module { single { ratings } }) }
    }
    afterSpec { stopKoin() }

    test("both repertoires and generators produce the same initial candidate across tiers for seeds 0 through 10").config(timeout = 4.minutes) {
        var completedLayouts = 0
        var completed = 0
        var withFiveCells = 0
        for (repertoire in CageRepertoire.entries) for (merge in listOf(false, true)) {
            for (size in listOf(6, 9, 11)) for (seed in 0L..10L) {
                val initialAttempts = DifficultySetting.entries.map { tier ->
                    val measurements = GenerationStageTimings()
                    val candidate = try {
                        val grid = factory.createCalculator(request(size, merge, tier, seed, repertoire)).constructCandidate(measurements)
                        grid.cages.map { cage -> listOf(cage.cageType, cage.cells.map { it.cellNumber }, cage.action, cage.result) }
                    } catch (e: CandidateConstructionException) {
                        listOf(e.reason)
                    }
                    measurements.layout to candidate
                }
                initialAttempts.distinct().size shouldBe 1
                val (layout, candidate) = initialAttempts.first()
                if (layout != null) completedLayouts++
                if (candidate.firstOrNull() is List<*>) completed++
                if (layout?.any { it.type.coordinates.size == 5 } == true) withFiveCells++
            }
        }
        (completed > 0) shouldBe true
        (withFiveCells > 0) shouldBe true
        println("INDEPENDENCE seedRange=0..10 settings=132 completedLayouts=$completedLayouts completed=$completed pentominoLayouts=$withFiveCells")
    }

    test("the application refuses contradictory and unspecified profiles before construction") {
        val ordinary = request(11, false, DifficultySetting.DISCOVERY, 1, CageRepertoire.Existing)
        val noSingletons = ordinary.copy(variant = ordinary.variant.copy(
            options = ordinary.variant.options.copy(singleCageUsage = SingleCageUsage.NO_SINGLE_CAGES),
        ))
        val uncalibrated = (9..11).flatMap { size ->
            val combinations = listOf(false, true).flatMap { show ->
                GridCageOperation.entries.flatMap { operation ->
                    SingleCageUsage.entries.map { singletonUsage ->
                        GameVariant(GridSize(size, size), ordinary.variant.options.copy(
                            showOperators = show, cageOperation = operation, singleCageUsage = singletonUsage,
                        ))
                    }
                }
            }
            combinations.filterNot(ratings::isSupported)
        }
        uncalibrated.size shouldBe 13
        val missing = uncalibrated.first { !(it.width == 11 && it.options.singleCageUsage == SingleCageUsage.NO_SINGLE_CAGES) }
        for ((request, reason) in listOf(
            noSingletons to GenerationConfigurationIssue.SingletonConflict,
            ordinary.copy(variant = missing) to GenerationConfigurationIssue.Uncalibrated,
        )) {
            coroutineScope {
                val service = GridCalculationService(acceptance = acceptance, calculate = { error("Construction was entered") })
                service.configurationIssue(request) shouldBe reason
                service.calculateCurrentGrid(request, this) { error("Invalid configuration was delivered") }
                withTimeout(5000) {
                    service.currentGridState.first { it == GridCalculationState.UNAVAILABLE }
                }
            }
        }
        println("PROFILES missing=${uncalibrated.joinToString()}")
    }

    test("every new pentomino can be certified and independently replayed on a disclosed fixture") {
        val variant = GameVariant(GridSize(5, 5), GameOptionsVariant.createClassic())
        val witness = List(25) { (it % 5 + it / 5) % 5 + 1 }
        for (type in GridCageType.entries.filter { it.coordinates.size == 5 }) {
            val grid = Grid(variant)
            val cage = GridCage.createWithCells(0, grid, GridCageAction.ACTION_ADD, grid.getCell(-type.coordinates.minOf { it.first }), type)
            cage.result = cage.cells.sumOf { witness[it.cellNumber] }
            grid.addCage(cage)
            for (cell in grid.cells.filter { !it.cellInAnyCage() }) {
                grid.addCage(GridCage.createWithSingleCellArithmetic(grid.cages.size, grid, cell, witness[cell.cellNumber]))
            }
            val puzzle = checkNotNull(PublicPuzzle.fromGrid(grid))
            PositiveDeductionSolver().solve(puzzle).status shouldBe DeductionStatus.Deduced
        }
    }

    test("actual foreground delivery matrix for geometry independence and expanded repertoire").config(timeout = 15.minutes) {
        var tested = 0
        for (repertoire in CageRepertoire.entries) {
            for (size in (6..11).toList() + (3..5)) for (merge in listOf(false, true)) for (tier in DifficultySetting.entries) {
                measureDelivery(request(size, merge, tier, 1, repertoire), ratings, acceptance)
                tested++
            }
        }
        tested shouldBe 180
    }

    test("isolated arithmetic retries on one geometry versus independent reconstruction").config(timeout = 2.minutes) {
        val request = request(6, false, DifficultySetting.DISCOVERY, 1, CageRepertoire.Existing)
        val variant = request.variant
        val witness = GridRandomizer(RandomPossibleDigitsShuffler(Random(1)), variant).createGridValues()
        val layout = GridCageCreator(SeededGenerationRandomizer(1), variant.gridSize, variant.options.singleCageUsage, witness)
            .createLayout()
        for (reuse in listOf(true, false)) {
            val outcomes = mutableMapOf<String, Int>()
            val elapsed = measureTime {
                for (seed in 0L..15L) {
                    val outcome = try {
                        val grid = if (reuse) incorporateCageArithmetic(variant, layout, witness, SeededGenerationRandomizer(seed)) {}
                        else factory.createCalculator(request.copy(seed = seed)).constructCandidate()
                        acceptance.evaluate(request, grid).name
                    } catch (e: CandidateConstructionException) {
                        e.reason.name
                    }
                    outcomes[outcome] = outcomes.getOrDefault(outcome, 0) + 1
                }
            }
            println("REUSE retained=$reuse trials=16 elapsedMs=${elapsed.inWholeMilliseconds} outcomes=$outcomes")
        }
    }
})

class GeometryHoldoutCheckpointTest : FunSpec({
    val ratings = GameDifficultyRatingService()
    val acceptance = VerifiedGenerationAcceptance(ratings)
    beforeSpec {
        startKoin { modules(GridCreationViaMergeModule().module(), module { single { ratings } }) }
    }
    afterSpec { stopKoin() }

    test("11x11 foreground holdout on seeds 0, 2, 5 and 10").config(timeout = 5.minutes) {
        var tested = 0
        for (seed in listOf(0L, 2L, 5L, 10L)) for (repertoire in CageRepertoire.entries) {
            for (merge in listOf(false, true)) for (tier in DifficultySetting.entries) {
                measureDelivery(request(11, merge, tier, seed, repertoire), ratings, acceptance)
                tested++
            }
        }
        tested shouldBe 80
    }
})

private fun request(size: Int, merge: Boolean, tier: DifficultySetting, seed: Long, repertoire: CageRepertoire) =
    GridGenerationRequest(
        GameVariant(GridSize(size, size), GameOptionsVariant.createClassic().copy(difficultiesSetting = setOf(tier))),
        useMergingAlgorithm = merge, seed = seed, repertoire = repertoire,
    )

private suspend fun measureDelivery(
    request: GridGenerationRequest,
    ratings: GameDifficultyRatingService,
    acceptance: VerifiedGenerationAcceptance,
) = coroutineScope {
    val pools = ManagementFactory.getMemoryPoolMXBeans().filter { it.type == MemoryType.HEAP }
    pools.forEach { it.resetPeakUsage() }
    val histogram = linkedMapOf<String, Int>()
    val shapes = linkedMapOf<String, Int>()
    val tierCounts = linkedMapOf<String, Int>()
    val singletonCounts = linkedMapOf<Int, Int>()
    val stageTotals = LongArray(7)
    var delivered: Grid? = null
    var accepted: GenerationAttempt? = null
    val service = GridCalculationService(
        acceptance = acceptance,
        currentBudgetMillis = 1250,
        observeAttempt = { attempt ->
            histogram.merge(attempt.outcome, 1, Int::plus)
            attempt.shapes.forEach { (shape, count) -> shapes.merge(shape, count, Int::plus) }
            attempt.singletons?.let { singletonCounts.merge(it, 1, Int::plus) }
            val timing = attempt.timings
            timing.assignedTier?.name?.let { tierCounts.merge(it, 1, Int::plus) }
            stageTotals[0] += timing.numerical.inWholeMicroseconds
            stageTotals[1] += timing.geometry.inWholeMicroseconds
            stageTotals[2] += timing.arithmetic.inWholeMicroseconds
            stageTotals[3] += timing.rating.inWholeMicroseconds
            stageTotals[4] += timing.uniqueness.inWholeMicroseconds
            stageTotals[5] += timing.proof.inWholeMicroseconds
            stageTotals[6] += timing.replay.inWholeMicroseconds
            if (attempt.outcome == "Accepted") accepted = attempt
        },
    )
    val elapsed = measureTime {
        service.calculateCurrentGrid(request, this) { delivered = it }
        withTimeout(6000) { service.currentGridState.first { it != GridCalculationState.CURRENTLY_CALCULATING } }
    }
    val architecture = if (request.repertoire == CageRepertoire.Existing) "B" else "C"
    val tier = request.variant.options.difficultiesSetting.single()
    val id = "architecture=$architecture size=${request.variant.width} merge=${request.useMergingAlgorithm} tier=$tier seed=${request.seed}"
    println("STAGE $id numericalUs=${stageTotals[0]} geometryUs=${stageTotals[1]} arithmeticUs=${stageTotals[2]} " +
        "ratingUs=${stageTotals[3]} uniqueUs=${stageTotals[4]} proofUs=${stageTotals[5]} replayUs=${stageTotals[6]} " +
        "rejections=$histogram assigned=$tierCounts singletonCounts=$singletonCounts shapes=$shapes")
    val board = delivered
    if (board != null) {
        ratings.difficultyOfGrid(board) shouldBe tier
        PuzzleVerifier().verify(PublicPuzzle.fromGrid(board)) shouldBe PuzzleVerification.Unique
        if (board.variant.width == 11) (board.cages.count { it.cells.size == 1 } in 3..7) shouldBe true
    }
    println("CHAIN $id budgetMs=1250 delivered=${board != null} elapsedMs=${elapsed.inWholeMilliseconds} " +
        "attempts=${histogram.values.sum()} peakHeapUpperBytes=${pools.sumOf { it.peakUsage.used }} " +
        "score=${accepted?.timings?.difficultyScore} density=${accepted?.timings?.initialCandidateDensity} " +
        "singletons=${accepted?.singletons}")
}
