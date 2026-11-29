package org.piepmeyer.gauguin.creation.cage

import org.piepmeyer.gauguin.creation.cage.BorderInfo.Direction
import org.piepmeyer.gauguin.creation.cage.BorderInfo.Direction.DOWN
import org.piepmeyer.gauguin.creation.cage.BorderInfo.Direction.LEFT
import org.piepmeyer.gauguin.creation.cage.BorderInfo.Direction.RIGHT
import org.piepmeyer.gauguin.creation.cage.BorderInfo.Direction.UP

internal fun rowAndColumnConstraints(coordinates: Array<Pair<Int, Int>>): (IntArray) -> Boolean {
    val peers = coordinates.indices.flatMap { i ->
        (i + 1 until coordinates.size).filter { j ->
            coordinates[i].first == coordinates[j].first || coordinates[i].second == coordinates[j].second
        }.map { j -> i to j }
    }
    return { values -> peers.all { (i, j) -> values[i] != values[j] } }
}

private data class Edge(val end: Pair<Int, Int>, val direction: Direction)

/** Traces the perimeter from the top-left vertex of the row-major anchor. */
internal fun traceCageBorder(coordinates: Array<Pair<Int, Int>>): List<BorderInfo> {
    val cells = coordinates.toSet()
    val edges = mutableMapOf<Pair<Int, Int>, Edge>()
    fun edge(from: Pair<Int, Int>, to: Pair<Int, Int>, direction: Direction) {
        check(edges.put(from, Edge(to, direction)) == null)
    }
    for ((x, y) in cells) {
        if ((x - 1 to y) !in cells) edge(x to y, x to y + 1, DOWN)
        if ((x to y + 1) !in cells) edge(x to y + 1, x + 1 to y + 1, RIGHT)
        if ((x + 1 to y) !in cells) edge(x + 1 to y + 1, x + 1 to y, UP)
        if ((x to y - 1) !in cells) edge(x + 1 to y, x to y, LEFT)
    }

    val runs = mutableListOf<Pair<Direction, Int>>()
    var position = 0 to 0
    repeat(edges.size) {
        val (end, direction) = edges.remove(position) ?: error("Incomplete cage perimeter")
        val last = runs.lastOrNull()
        if (last?.first == direction) runs[runs.lastIndex] = direction to last.second + 1
        else runs += direction to 1
        position = end
    }
    check(position == (0 to 0))
    return runs.mapIndexed { index, (direction, length) ->
        val last = runs[(index + runs.size - 1) % runs.size].first
        val next = runs[(index + 1) % runs.size].first
        BorderInfo(direction, length, turn(last, direction) + turn(direction, next))
    }
}

private fun turn(from: Direction, to: Direction): Int =
    if ((from == DOWN && to == RIGHT) || (from == RIGHT && to == UP) ||
        (from == UP && to == LEFT) || (from == LEFT && to == DOWN)
    ) 1 else -1
