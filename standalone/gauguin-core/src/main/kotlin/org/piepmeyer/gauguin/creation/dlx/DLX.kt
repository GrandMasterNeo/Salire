package org.piepmeyer.gauguin.creation.dlx

open class DLX(
    numberOfColumns: Int,
    numberOfNodes: Int,
    private val solvetype: SolveType,
    primaryColumns: Int = numberOfColumns,
    private val checkpoint: () -> Unit = {},
    private val onFirstSolution: (List<Int>) -> Unit = {},
) {
    private val root = DLXColumn()
    private val trysolution = mutableListOf<Int>()
    private var columnHeaders: Array<DLXColumn> = Array(numberOfColumns) { DLXColumn() }
    private var nodes: Array<DLXNode?> = arrayOfNulls(numberOfNodes + 1)
    private var numnodes = 0
    private var lastNodeAdded: DLXNode? = null
    private var numberOfSolutions = 0
    private var previousRow = -1

    init {
        var previous = root
        for (i in 0 until primaryColumns) {
            previous.right = columnHeaders[i]
            columnHeaders[i].left = previous
            previous = columnHeaders[i]
        }
        root.left = previous
        previous.right = root
        for (i in primaryColumns until numberOfColumns) {
            columnHeaders[i].left = columnHeaders[i]
            columnHeaders[i].right = columnHeaders[i]
        }
    }

    private fun coverColumn(column: DLXColumn) {
        column.right!!.left = column.left
        column.left!!.right = column.right
        var i = column.down
        while (i !== column) {
            var j = i!!.right
            while (j !== i) {
                j!!.down!!.up = j.up
                j.up!!.down = j.down
                (j as DLXNode).column.decrementSize()
                j = j.right
            }
            i = i.down
        }
    }

    private fun uncoverColumn(column: DLXColumn) {
        var i = column.up
        while (i !== column) {
            var j = i!!.left
            while (j !== i) {
                (j as DLXNode).column.incrementSize()
                j.down!!.up = j
                j.up!!.down = j
                j = j.left
            }
            i = i.up
        }
        column.right!!.left = column
        column.left!!.right = column
    }

    private fun chooseMinCol(): DLXColumn? {
        var minsize = Int.MAX_VALUE
        var search = root.right as DLXColumn
        var mincol = search

        while (search !== root) {
            if (search.size < minsize) {
                mincol = search
                minsize = mincol.size
                if (minsize == 0) {
                    break
                }
            }
            search = search.right as DLXColumn
        }

        return if (minsize == 0) {
            null
        } else {
            mincol
        }
    }

    fun addNode(
        column: Int,
        row: Int,
    ) {
        val node = DLXNode(columnHeaders[column], row)
        nodes[++numnodes] = node

        if (previousRow == row) {
            node.left = lastNodeAdded
            node.right = lastNodeAdded!!.right
            lastNodeAdded!!.right = node
            node.right!!.left = node
        } else {
            previousRow = row
            node.left = node
            node.right = node
        }
        lastNodeAdded = node
    }

    fun solve(): Int {
        numberOfSolutions = 0
        search(0)
        return numberOfSolutions
    }

    private fun search(k: Int) {
        checkpoint()
        if (root.right === root) {
            numberOfSolutions++
            if (numberOfSolutions == 1) onFirstSolution(trysolution.take(k))
            return
        }

        val chosenCol = chooseMinCol()

        if (chosenCol != null) {
            coverColumn(chosenCol)
            var r = chosenCol.down
            while (r !== chosenCol) {
                if (k >= trysolution.size) {
                    trysolution.add((r as DLXNode).row)
                } else {
                    trysolution[k] = (r as DLXNode).row
                }

                coverColumns(r)

                search(k + 1)

                if (isSolved()) {
                    return
                }

                uncoverColumns(r)
                r = r.down
            }
            uncoverColumn(chosenCol)
        }
    }

    private fun uncoverColumns(r: DLXNode) {
        var j = r.left
        while (j !== r) {
            uncoverColumn((j as DLXNode).column)
            j = j.left
        }
    }

    private fun coverColumns(r: DLXNode) {
        var j = r.right

        while (j !== r) {
            coverColumn((j as DLXNode).column)
            j = j.right
        }
    }

    private fun isSolved(): Boolean =
        (solvetype == SolveType.ONE && numberOfSolutions > 0) ||
            (solvetype == SolveType.MULTIPLE && numberOfSolutions > 1)

    enum class SolveType {
        ONE,
        MULTIPLE,
    }
}
