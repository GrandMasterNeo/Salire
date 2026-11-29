package org.piepmeyer.gauguin.game

import org.piepmeyer.gauguin.math.PublicPuzzle

/** Answer-free snapshot of the currently active board. It carries no live cells. */
data class DeductionBoard(
    val puzzle: PublicPuzzle,
    val puzzleId: String,
    val revision: Long,
    val entries: List<Int?>,
    val notes: List<Set<Int>>,
)

sealed interface DeductionEdit {
    val cell: Int
    val digit: Int

    data class Place(override val cell: Int, override val digit: Int) : DeductionEdit

    data class Exclude(override val cell: Int, override val digit: Int) : DeductionEdit
}
