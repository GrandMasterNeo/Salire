package org.piepmeyer.gauguin.creation.cage

import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.creation.CandidateConstructionException
import org.piepmeyer.gauguin.creation.ConstructionRejection
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.SingleCageUsage
import kotlin.math.sqrt

private const val MAX_LAYOUT_ATTEMPTS = 4_096

/** Construction receives no tier, operation set or clue targets. */
class GridCageCreator(
    private val randomizer: Randomizer,
    private val size: GridSize,
    private val singletonUsage: SingleCageUsage,
    private val witness: IntArray,
    repertoire: CageRepertoire = CageRepertoire.Existing,
) {
    private val shapes = repertoire.classic.filter { it != GridCageType.SINGLE }

    fun createLayout(checkpoint: () -> Unit = {}): List<CagePlacement> {
        repeat(MAX_LAYOUT_ATTEMPTS) {
            checkpoint()
            val layout = placeCages(checkpoint)
            if (layout != null) return layout
        }
        throw CandidateConstructionException(ConstructionRejection.Placement)
    }

    private fun placeCages(checkpoint: () -> Unit): List<CagePlacement>? {
        val layout = mutableListOf<CagePlacement>()
        val occupied = BooleanArray(size.surfaceArea)
        if (singletonUsage == SingleCageUsage.FIXED_NUMBER) {
            val count = (sqrt(size.surfaceArea.toDouble()) / 2).toInt()
            for (index in fixedSingletons(size, witness, count, randomizer)) {
                layout.add(CagePlacement(index, GridCageType.SINGLE))
                occupied[index] = true
            }
        }

        for (index in occupied.indices) {
            checkpoint()
            if (occupied[index]) continue
            val row = index / size.width
            val column = index % size.width
            val candidates = shapes.toMutableList()
            var selected: GridCageType? = null
            while (candidates.isNotEmpty()) {
                val type = candidates.random(randomizer.random())
                if (type.coordinates.all { (dx, dy) ->
                        val x = column + dx
                        val y = row + dy
                        x in 0 until size.width && y in 0 until size.height && !occupied[y * size.width + x]
                    }) {
                    selected = type
                    break
                }
                candidates.remove(type)
            }
            val type = selected ?: if (singletonUsage == SingleCageUsage.DYNAMIC) GridCageType.SINGLE else return null
            val placement = CagePlacement(index, type)
            placement.indices(size.width).forEach { occupied[it] = true }
            layout.add(placement)
        }
        val count = layout.count { it.type == GridCageType.SINGLE }
        return if (size.width == 11 && size.height == 11 && count !in 3..7) null else layout
    }
}
