package org.piepmeyer.gauguin.creation.cage

import org.piepmeyer.gauguin.Randomizer
import org.piepmeyer.gauguin.creation.CandidateConstructionException
import org.piepmeyer.gauguin.creation.ConstructionRejection
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCage
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.options.GameVariant

data class CagePlacement(val anchor: Int, val type: GridCageType) {
    fun indices(width: Int): List<Int> = type.coordinates.map { (x, y) -> anchor + y * width + x }
}

/** The legacy spread of fixed clues uses distinct rows, columns and witness digits. */
fun fixedSingletons(size: GridSize, witness: IntArray, count: Int, randomizer: Randomizer): List<Int> {
    val rows = BooleanArray(size.height)
    val columns = BooleanArray(size.width)
    val digits = mutableSetOf<Int>()
    return List(count) {
        val eligible = witness.indices.filter { index ->
            !rows[index / size.width] && !columns[index % size.width] && witness[index] !in digits
        }
        if (eligible.isEmpty()) throw CandidateConstructionException(ConstructionRejection.Placement)
        val index = eligible[randomizer.nextInt(eligible.size)]
        rows[index / size.width] = true
        columns[index % size.width] = true
        digits.add(witness[index])
        index
    }
}

/** Applies arithmetic after the partition is fixed. The completed grid retains only public clues. */
fun incorporateCageArithmetic(
    variant: GameVariant,
    layout: List<CagePlacement>,
    witness: IntArray,
    randomizer: Randomizer,
    checkpoint: () -> Unit,
): Grid {
    val grid = Grid(variant)
    for ((id, placement) in layout.withIndex()) {
        checkpoint()
        val values = placement.indices(variant.width).map { witness[it] }
        if (values.groupingBy { it }.eachCount().values.any { it > 2 }) {
            throw CandidateConstructionException(ConstructionRejection.RepeatedValue)
        }
        val operation = GridCageOperationDecider(randomizer, values, variant.options.cageOperation).decideOperation()
        val target = try {
            if (operation == GridCageAction.ACTION_NONE) values.single()
            else GridCageResultCalculator(operation, values).calculateResultFromAction()
        } catch (_: ArithmeticException) {
            throw CandidateConstructionException(ConstructionRejection.Arithmetic)
        }
        if (target !in -PublicPuzzle.MAX_GENERATED_TARGET..PublicPuzzle.MAX_GENERATED_TARGET) {
            throw CandidateConstructionException(ConstructionRejection.Arithmetic)
        }
        val anchor = grid.getCell(placement.anchor)
        val cage = if (operation == GridCageAction.ACTION_NONE) {
            GridCage.createWithSingleCellArithmetic(id, grid, anchor, target)
        } else {
            GridCage.createWithCells(id, grid, operation, anchor, placement.type).also { it.result = target }
        }
        grid.addCage(cage)
    }
    return grid
}
