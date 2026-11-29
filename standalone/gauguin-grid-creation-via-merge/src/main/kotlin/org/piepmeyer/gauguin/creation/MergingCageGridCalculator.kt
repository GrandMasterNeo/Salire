package org.piepmeyer.gauguin.creation

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import org.piepmeyer.gauguin.RandomSingleton
import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.creation.cage.CagePlacement
import org.piepmeyer.gauguin.creation.cage.CageRepertoire
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.creation.cage.fixedSingletons
import org.piepmeyer.gauguin.creation.cage.incorporateCageArithmetic
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.PuzzleVerification
import org.piepmeyer.gauguin.math.PuzzleVerifier
import org.piepmeyer.gauguin.options.GameVariant
import org.piepmeyer.gauguin.options.SingleCageUsage
import kotlin.math.sqrt
import kotlin.time.measureTimedValue

class MergingCageGridCalculator(
    val variant: GameVariant,
    private val randomizer: Randomizer = RandomSingleton.instance,
    private val shuffler: PossibleDigitsShuffler = RandomPossibleDigitsShuffler(),
    private val repertoire: CageRepertoire = CageRepertoire.Existing,
    private val arithmeticRandomizer: Randomizer? = null,
) : GridCalculator {
    override suspend fun constructCandidate(timings: GenerationStageTimings?): Grid {
        val context = currentCoroutineContext()
        val checkpoint = { context.ensureActive() }
        val (witness, numericalTime) = measureTimedValue { GridRandomizer(shuffler, variant).createGridValues(checkpoint) }
        timings?.numerical = numericalTime
        val (partition, geometryTime) = measureTimedValue {
            MergedCageLayout(variant.gridSize, variant.options.singleCageUsage, repertoire, randomizer)
                .createLayout(witness, checkpoint)
        }
        timings?.apply {
            geometry = geometryTime
            layout = partition
        }
        val (grid, arithmeticTime) = measureTimedValue {
            incorporateCageArithmetic(
                variant, partition, witness, arithmeticRandomizer ?: SeededGenerationRandomizer(randomizer.random().nextLong()),
                checkpoint,
            )
        }
        timings?.arithmetic = arithmeticTime
        return grid
    }

    /** Direct calculator use retains the independent uniqueness guarantee. */
    override suspend fun calculate(): Grid {
        return withTimeoutOrNull(5_000) {
            repeat(4_096) {
                val grid = try {
                    constructCandidate()
                } catch (_: CandidateConstructionException) {
                    return@repeat
                }
                val result = PuzzleVerifier().verify(PublicPuzzle.fromGrid(grid))
                currentCoroutineContext().ensureActive()
                if (result == PuzzleVerification.Unique) return@withTimeoutOrNull grid
            }
            null
        } ?: throw GridGenerationBudgetExceeded("No unique merged puzzle within the candidate budget")
    }
}

/** Starts with singleton components and coalesces connected neighbors in seeded order. */
private class MergedCageLayout(
    private val size: GridSize,
    private val singletonUsage: SingleCageUsage,
    repertoire: CageRepertoire,
    private val randomizer: Randomizer,
) {
    private val shapes = repertoire.merge.associateBy { type ->
        type.coordinates.sortedWith(compareBy({ it.second }, { it.first }))
    }
    private val largestShape = repertoire.merge.maxOf { it.coordinates.size }

    fun createLayout(witness: IntArray, checkpoint: () -> Unit): List<CagePlacement> {
        val large = size.width == 11 && size.height == 11
        val fixedCount = (sqrt(size.surfaceArea.toDouble()) / 2).toInt()
        val reserveCount = when {
            singletonUsage == SingleCageUsage.FIXED_NUMBER -> fixedCount
            large && singletonUsage == SingleCageUsage.DYNAMIC -> 3
            else -> 0
        }
        val reserved = fixedSingletons(size, witness, reserveCount, randomizer).toSet()
        val owners = IntArray(size.surfaceArea) { it }
        val cages = owners.associateWithTo(mutableMapOf()) { CagePlacement(it, GridCageType.SINGLE) }
        val boardWidth = size.width
        val edges = buildList {
            for (index in owners.indices) {
                if (index in reserved) continue
                val right = index + 1
                val below = index + boardWidth
                if (index % boardWidth < boardWidth - 1 && right !in reserved) add(index to right)
                if (below < owners.size && below !in reserved) add(index to below)
            }
        }.shuffled(randomizer.random())

        for ((a, b) in edges) {
            checkpoint()
            val first = owners[a]
            val second = owners[b]
            if (first == second) continue
            val left = cages.getValue(first)
            val right = cages.getValue(second)
            if (left.type.coordinates.size + right.type.coordinates.size > largestShape) continue
            val cells = (left.indices(size.width) + right.indices(size.width)).sorted()
            val anchor = cells.first()
            val column = anchor % size.width
            val row = anchor / size.width
            val type = shapes[cells.map { (it % size.width - column) to (it / size.width - row) }] ?: continue
            cages.remove(first)
            cages.remove(second)
            cages[anchor] = CagePlacement(anchor, type)
            cells.forEach { owners[it] = anchor }
        }
        val layout = cages.values.sortedBy { it.anchor }
        val singles = layout.count { it.type == GridCageType.SINGLE }
        val acceptable = when {
            large && singles !in 3..7 -> false
            singletonUsage == SingleCageUsage.NO_SINGLE_CAGES -> singles == 0
            singletonUsage == SingleCageUsage.FIXED_NUMBER -> singles == fixedCount
            else -> true
        }
        if (!acceptable) throw CandidateConstructionException(ConstructionRejection.SingletonCount)
        return layout
    }
}
