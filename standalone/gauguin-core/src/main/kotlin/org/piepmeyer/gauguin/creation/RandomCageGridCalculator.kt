package org.piepmeyer.gauguin.creation

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.piepmeyer.gauguin.RandomSingleton
import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.creation.cage.CageRepertoire
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.PuzzleVerification
import org.piepmeyer.gauguin.math.PuzzleVerifier
import org.piepmeyer.gauguin.options.GameVariant

private val logger = KotlinLogging.logger {}

class RandomCageGridCalculator(
    private val variant: GameVariant,
    private val randomizer: Randomizer = RandomSingleton.instance,
    private val shuffler: PossibleDigitsShuffler = RandomPossibleDigitsShuffler(randomizer.random()),
    private val repertoire: CageRepertoire = CageRepertoire.Existing,
    private val arithmeticRandomizer: Randomizer? = null,
) : GridCalculator {
    private val creator = GridCreator(variant, randomizer, shuffler, repertoire, arithmeticRandomizer)

    override suspend fun constructCandidate(timings: GenerationStageTimings?): Grid {
        val context = currentCoroutineContext()
        return creator.createRandomizedGridWithCages(timings) { context.ensureActive() }
    }

    override suspend fun calculate(): Grid {
        var dlxNumber = 0
        var numAttempts = 0
        var sumDLXDuration: Long = 0
        var difficultyRejects = 0
        var uniquenessRejects = 0
        val rejectedDifficultyCounts = mutableMapOf<String, Int>()
        val uniquenessSolutionCounts = mutableMapOf<Int, Int>()
        var maxSingleDlxMs = 0L
        val cageShapeCounts = mutableMapOf<String, Int>()
        val cageOperationCounts = mutableMapOf<String, Int>()
        var invalidCageTargets = 0
        var cagePlacementRejects = 0
        val startedAt = System.nanoTime()
        val difficultyGate = DifficultyAwareGridCreator(variant, randomizer, shuffler)
        // Load calibration once; diagnostics must not reload it for every rejected candidate.
        val diagnosticDifficultyRater = org.piepmeyer.gauguin.difficulty.GameDifficultyRater()

        // A failed search must terminate explicitly instead of looping indefinitely.
        // Override in bounded diagnostic tests without changing puzzle acceptance rules.
        val maxAttempts = Integer.getInteger("gauguin.generation.maxAttempts", 100_000).coerceAtLeast(1)
        val maxMillis = java.lang.Long.getLong("gauguin.generation.maxMillis", 300_000L).coerceAtLeast(1L)
        // Checkpoints are observational only; never change puzzle acceptance.
        val diagnosticStartMs = java.lang.Long.getLong("gauguin.generation.diagnosticStartMs", 30_000L)
        val deepStartMs = java.lang.Long.getLong("gauguin.generation.deepStartMs", 50_000L)
        val diagnosticRejectThreshold = Integer.getInteger("gauguin.generation.diagnosticRejectThreshold", 5_000)
        var diagnosticReported = false
        var deepReported = false
        lateinit var grid: Grid

        try {
        do {
            currentCoroutineContext().ensureActive()
            val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000
            if (numAttempts >= maxAttempts || elapsedMs >= maxMillis) {
                throw GridGenerationBudgetExceeded("Generation budget exhausted: attempts=$numAttempts difficultyRejected=$difficultyRejects uniquenessRejected=$uniquenessRejects dlxMs=$sumDLXDuration elapsedMs=$elapsedMs maxAttempts=$maxAttempts maxMillis=$maxMillis difficultyRatings=${rejectedDifficultyCounts.toSortedMap()} dlxSolutionCounts=${uniquenessSolutionCounts.toSortedMap()} maxSingleDlxMs=$maxSingleDlxMs invalidCageTargets=$invalidCageTargets cagePlacementRejected=$cagePlacementRejects cageShapes=${cageShapeCounts.toSortedMap()} cageOperations=${cageOperationCounts.toSortedMap()}")
            }

            if (!diagnosticReported && (elapsedMs >= diagnosticStartMs || difficultyRejects >= diagnosticRejectThreshold)) {
                diagnosticReported = true
                println("GENERATION_CHECKPOINT level=diagnostic candidates=$numAttempts elapsedMs=$elapsedMs difficultyRejected=$difficultyRejects uniquenessRejected=$uniquenessRejects")
                System.out.flush()
            }
            if (!deepReported && elapsedMs >= deepStartMs) {
                deepReported = true
                println("GENERATION_CHECKPOINT level=deep candidates=$numAttempts elapsedMs=$elapsedMs difficultyRatings=${rejectedDifficultyCounts.toSortedMap()} dlxSolutionCounts=${uniquenessSolutionCounts.toSortedMap()} maxSingleDlxMs=$maxSingleDlxMs")
                System.out.flush()
            }
            dlxNumber = 0
            numAttempts++
            grid = try {
                constructCandidate()
            } catch (rejected: CandidateConstructionException) {
                if (rejected.reason == ConstructionRejection.Placement) cagePlacementRejects++ else invalidCageTargets++
                continue
            }
            if (grid.cages.any { it.result !in -PublicPuzzle.MAX_GENERATED_TARGET..PublicPuzzle.MAX_GENERATED_TARGET }) {
                invalidCageTargets++
                continue
            }
            for (cage in grid.cages) {
                val shape = cage.cageType.name
                val operation = cage.action.name
                cageShapeCounts[shape] = (cageShapeCounts[shape] ?: 0) + 1
                cageOperationCounts[operation] = (cageOperationCounts[operation] ?: 0) + 1
            }
            if (!difficultyGate.isWantedDifficulty(grid)) {
                difficultyRejects++
                // Report the distribution without changing acceptance criteria.
                val rated = (diagnosticDifficultyRater.difficulty(grid)?.name ?: "UNRATED")
                rejectedDifficultyCounts[rated] = (rejectedDifficultyCounts[rated] ?: 0) + 1
                // Never reuse a previous candidate's successful DLX result.
                dlxNumber = 0
                continue
            }
            val dlxMillis = System.currentTimeMillis()
            val remainingMillis = maxMillis - (System.nanoTime() - startedAt) / 1_000_000
            val verification = PuzzleVerifier(timeoutMillis = remainingMillis.coerceIn(0, 5_000))
                .verify(PublicPuzzle.fromGrid(grid))
            currentCoroutineContext().ensureActive()
            dlxNumber = when (verification) {
                PuzzleVerification.Unique -> 1
                PuzzleVerification.Unsatisfiable -> 0
                PuzzleVerification.Nonunique -> 2
                else -> -1
            }
            val dlxDuration = System.currentTimeMillis() - dlxMillis
            sumDLXDuration += dlxDuration
            maxSingleDlxMs = maxOf(maxSingleDlxMs, dlxDuration)
            uniquenessSolutionCounts[dlxNumber] = (uniquenessSolutionCounts[dlxNumber] ?: 0) + 1
            logger.debug { "DLX Num Solns = $dlxNumber in $dlxDuration ms" }

            if (dlxNumber != 1) uniquenessRejects++
            if (dlxNumber == 0) {
                logger.debug { grid.toString() }
            }
        } while (dlxNumber != 1)

        grid.clearUserValues()
        return grid
        } finally {
            // Includes cancellation and timeouts; do not lose rejection evidence on failed jobs.
            val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000
            val summary = "GENERATION_SUMMARY candidates=$numAttempts difficultyRejected=$difficultyRejects uniquenessRejected=$uniquenessRejects dlxMs=$sumDLXDuration elapsedMs=$elapsedMs"
            logger.warn { summary }
            println(summary)
            println("GENERATION_REJECTION_DIAGNOSTIC difficultyRatings=${rejectedDifficultyCounts.toSortedMap()} dlxSolutionCounts=${uniquenessSolutionCounts.toSortedMap()} maxSingleDlxMs=$maxSingleDlxMs")
            println("CAGE_CONSTRUCTION_DIAGNOSTIC invalidTargets=$invalidCageTargets shapes=${cageShapeCounts.toSortedMap()} operations=${cageOperationCounts.toSortedMap()}")
            System.out.flush()
        }
    }
}
