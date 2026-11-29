package org.piepmeyer.gauguin.game

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.koin.core.annotation.InjectedParam
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCageAction
import org.piepmeyer.gauguin.grid.GridCell
import org.piepmeyer.gauguin.grid.GridView
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.PuzzleVerifier
import org.piepmeyer.gauguin.preferences.ApplicationPreferences
import org.piepmeyer.gauguin.preferences.StatisticsManagerWriting
import org.piepmeyer.gauguin.undo.UndoManager
import org.piepmeyer.gauguin.undo.UndoManagerImpl

private val logger = KotlinLogging.logger {}

enum class FastFinishingModeState {
    Fast,
    Regular,
}

enum class RevealCellResult {
    Revealed,
    Unchanged,
    Unavailable,
}

class Game(
    initalGrid: Grid,
    var gridUI: GridView,
    @InjectedParam private val statisticsManager: StatisticsManagerWriting,
    @InjectedParam private val applicationPreferences: ApplicationPreferences,
) {
    private var vipSolvedListeners = mutableListOf<GameSolvedListener>()
    private var solvedListeners = mutableListOf<GameSolvedListener>()
    private val reopenedListeners = mutableListOf<() -> Unit>()

    private val mutableGridState = MutableStateFlow(initalGrid)
    private val mutableFastFinishingModeState = MutableStateFlow(FastFinishingModeState.Regular)
    private val mutableDeductionRevision = MutableStateFlow(0L)

    val gridState: StateFlow<Grid> = mutableGridState.asStateFlow()
    val fastFinishingModeState: StateFlow<FastFinishingModeState> = mutableFastFinishingModeState.asStateFlow()
    val deductionRevision: StateFlow<Long> = mutableDeductionRevision.asStateFlow()

    private var gameMode: GameMode = RegularGameMode(this, applicationPreferences)

    var grid: Grid = initalGrid
        private set

    val undoManager: UndoManager = UndoManagerImpl { grid }

    var lastPossibles = emptySet<Int>()
    private var pendingReveal: Job? = null

    @Synchronized
    fun invalidateDeduction() {
        mutableDeductionRevision.value++
    }

    @Synchronized
    fun deductionBoard(): DeductionBoard? {
        if (!grid.isActive) return null
        val puzzle = PublicPuzzle.fromGrid(grid) ?: return null
        return DeductionBoard(
            puzzle,
            grid.puzzleId,
            deductionRevision.value,
            grid.cells.map { it.userValue },
            grid.cells.map { it.possibles.toSet() },
        )
    }

    /** Recheck the verified preview against live state in the same transaction as its one-cell edit. */
    @Synchronized
    fun applyDeduction(edit: DeductionEdit, isCurrent: (DeductionBoard) -> Boolean): Boolean {
        val board = deductionBoard() ?: return false
        if (!isCurrent(board) || edit.digit !in board.puzzle.digits) return false
        val cell = grid.cells.getOrNull(edit.cell) ?: return false
        if (cell.isUserValueSet) return false
        when (edit) {
            is DeductionEdit.Place -> enterNumber(edit.digit, cell, updatePeerPencils = false, revealed = false, deduction = true)
            is DeductionEdit.Exclude -> {
                if (!cell.isPossible(edit.digit)) return false
                gridHasBeenPlayed()
                clearLastModified()
                undoManager.saveUndo(cell, false)
                cell.removePossible(edit.digit)
                invalidateDeduction()
                gridUI.invalidate()
            }
        }
        return true
    }

    fun enterFastFinishingMode() {
        gameMode = FastFinishingGameMode(this)
        mutableFastFinishingModeState.value = FastFinishingModeState.Fast
        lastPossibles = emptySet()

        gridUI.invalidate()
    }

    fun exitFastFinishingMode() {
        gameMode = RegularGameMode(this, applicationPreferences)
        mutableFastFinishingModeState.value = FastFinishingModeState.Regular
        lastPossibles = emptySet()

        gridUI.invalidate()
    }

    @Synchronized
    fun useGrid(newGrid: Grid) {
        pendingReveal?.cancel()
        pendingReveal = null
        logger.info { "Updating grid, old grid: ${grid.detailedToString()}" }
        logger.info { "Updating grid, new grid: ${newGrid.detailedToString()}" }
        grid = newGrid
        undoManager.clearRedo()
        invalidateDeduction()
        gridUI.grid = grid

        ensureNotInFastFinishingMode()

        lastPossibles = emptySet()
        grid.updateDuplicatedNumbersInRowOrColumn()

        mutableGridState.value = grid
        logger.info { "Updated grid to: ${grid.detailedToString()}" }
    }

    @Synchronized
    fun enterNumber(
        number: Int,
        cell: GridCell? = null,
        updatePeerPencils: Boolean = true,
    ) = enterNumber(number, cell, updatePeerPencils, revealed = false)

    private fun enterNumber(
        number: Int,
        cell: GridCell?,
        updatePeerPencils: Boolean,
        revealed: Boolean,
        deduction: Boolean = false,
    ) {
        val cellToEnterNumber = cell ?: grid.selectedCell ?: return

        if (!grid.isActive) {
            return
        }

        gridHasBeenPlayed()

        clearLastModified()
        undoManager.saveUndo(cellToEnterNumber, false, deductionPlacement = deduction)
        if (revealed) cellToEnterNumber.isRevealed = true
        if (deduction) {
            cellToEnterNumber.setUserValueIntern(number)
            cellToEnterNumber.isInvalidHighlight = false
        } else {
            cellToEnterNumber.setUserValueExtern(number)
        }

        if (updatePeerPencils && applicationPreferences.removePencils()) {
            removePossibles(cellToEnterNumber)
        }

        if (grid.isSolved()) {
            gridHasJustBeenSolved(deduction)
        }

        invalidateDeduction()
        userValueChanged()

        gridUI.requestFocus()
        gridUI.invalidate()
    }

    private fun gridHasJustBeenSolved(deduction: Boolean) {
        grid.isActive = false

        grid.selectedCell = null
        grid.cells.forEach { it.isSelected = false }

        ensureNotInFastFinishingMode()

        if (!grid.deductionCompletionRecorded) {
            statisticsManager.gridSolvedByEnteringNumber(grid)
            grid.deductionCompletionRecorded = deduction
        }

        vipSolvedListeners.forEach { it.puzzleSolved() }
        solvedListeners.forEach { it.puzzleSolved() }
    }

    private fun userValueChanged() = grid.userValueChanged()

    suspend fun revealCell(cell: GridCell): RevealCellResult =
        revealCell(cell) { puzzle, cellNumber ->
            withContext(Dispatchers.Default) { PuzzleVerifier().revealValue(puzzle, cellNumber) }
        }

    internal suspend fun revealCell(
        cell: GridCell,
        verify: suspend (PublicPuzzle, Int) -> Int?,
    ): RevealCellResult = coroutineScope {
        val request = coroutineContext[Job]!!
        val activeGrid: Grid
        val puzzle: PublicPuzzle
        val entry: Int?
        val notes: Set<Int>
        synchronized(this@Game) {
            activeGrid = grid
            if (!activeGrid.isActive || activeGrid.selectedCell !== cell ||
                activeGrid.cells.getOrNull(cell.cellNumber) !== cell
            ) return@coroutineScope RevealCellResult.Unchanged
            puzzle = PublicPuzzle.fromGrid(activeGrid) ?: return@coroutineScope RevealCellResult.Unavailable
            entry = cell.userValue
            notes = cell.possibles
            pendingReveal?.cancel()
            pendingReveal = request
        }

        try {
            val value = verify(puzzle, cell.cellNumber)
            synchronized(this@Game) {
                ensureActive()
                if (pendingReveal !== request || grid !== activeGrid || !grid.isActive ||
                    grid.selectedCell !== cell || cell.userValue != entry || cell.possibles != notes
                ) return@synchronized RevealCellResult.Unchanged
                if (value == null) return@synchronized RevealCellResult.Unavailable
                if (value == entry) return@synchronized RevealCellResult.Unchanged

                enterNumber(value, cell, updatePeerPencils = false, revealed = true)
                RevealCellResult.Revealed
            }
        } finally {
            synchronized(this@Game) {
                if (pendingReveal === request) pendingReveal = null
            }
        }
    }

    private fun ensureNotInFastFinishingMode() {
        if (mutableFastFinishingModeState.value == FastFinishingModeState.Fast) {
            exitFastFinishingMode()
        }
    }

    fun addGameVipSolvedHandler(listener: GameSolvedListener) {
        vipSolvedListeners.add(listener)
    }

    fun addGameSolvedHandler(listener: GameSolvedListener) {
        solvedListeners.add(listener)
    }

    fun addGameReopenedHandler(listener: () -> Unit) {
        reopenedListeners.add(listener)
    }

    @Synchronized
    fun enterPossibleNumber(number: Int) {
        val selectedCell = grid.selectedCell ?: return
        if (!grid.isActive) {
            return
        }

        gridHasBeenPlayed()

        gameMode.enterPossibleNumber(selectedCell, number)

        gridUI.requestFocus()
        gridUI.invalidate()
    }

    @Synchronized
    internal fun enterPossibleNumberCore(
        selectedCell: GridCell,
        number: Int,
    ) {
        clearLastModified()
        undoManager.saveUndo(selectedCell, false)
        selectedCell.userValue?.let { userValue ->
            selectedCell.clearUserValue()
            selectedCell.togglePossible(userValue)
            userValueChanged()
        }
        selectedCell.togglePossible(number)
        lastPossibles = selectedCell.possibles.toSet()
        invalidateDeduction()
    }

    private fun gridHasBeenPlayed() {
        if (!grid.startedToBePlayed) {
            grid.startedToBePlayed = true

            statisticsManager.puzzleStartedToBePlayed()
        }
    }

    private fun removePossibles(
        selectedCell: GridCell,
        saveUndo: Boolean = true,
    ) {
        val possibleCells = grid.getPossiblesInRowCol(selectedCell)
        for (cell in possibleCells) {
            if (saveUndo) {
                undoManager.saveUndo(cell, true)
                cell.isLastModified = true
            }
            selectedCell.userValue?.let { userValue -> cell.removePossible(userValue) }
        }
    }

    fun cellClicked(cell: GridCell) {
        selectCell(cell)

        gameMode.cellClicked(cell)

        gridUI.requestFocus()
        gridUI.invalidate()
    }

    fun selectCell(cell: GridCell) {
        if (grid.selectedCell == cell) {
            return
        }

        grid.selectedCell = cell

        grid.cells.forEach { it.isSelected = false }

        cell.isSelected = true
    }

    @Synchronized
    fun eraseSelectedCell() {
        val selectedCell = grid.selectedCell ?: return

        if (!grid.isActive) {
            return
        }

        if (selectedCell.isUserValueSet || selectedCell.possibles.isNotEmpty()) {
            clearLastModified()
            undoManager.saveUndo(selectedCell, false)
            selectedCell.clearUserValue()
            selectedCell.clearPossibles()
            invalidateDeduction()
            userValueChanged()
        }
    }

    @Synchronized
    fun clearSelectedPencilMarks() {
        val cell = grid.selectedCell ?: return
        if (!grid.isActive || cell.possibles.isEmpty()) return
        clearLastModified()
        undoManager.saveUndo(cell, false)
        cell.clearPossibles()
        invalidateDeduction()
        gridUI.invalidate()
    }

    fun longClickOnSelectedCell(): Boolean {
        val selectedCell = grid.selectedCell ?: return false

        if (!grid.isActive) {
            return false
        }

        gameMode.cellLongClicked(selectedCell)

        return true
    }

    @Synchronized
    internal fun copyPossiblesFromLastEnteredCell(selectedCell: GridCell) {
        if (lastPossibles.isNotEmpty()) {
            undoManager.saveUndo(selectedCell, false)
            selectedCell.possibles = lastPossibles
            invalidateDeduction()
            gridUI.invalidate()
        }
    }

    private fun clearUserValues() {
        ensureNotInFastFinishingMode()
        lastPossibles = emptySet()

        grid.clearUserValues()
        gridUI.invalidate()
    }

    private fun clearLastModified() {
        grid.clearLastModified()
        gridUI.invalidate()
    }

    fun markInvalidChoices() {
        grid.markInvalidChoices()
        gridUI.invalidate()
    }

    @Synchronized
    fun canUndo(): Boolean = undoManager.undoPossible() &&
        (grid.isActive || (grid.deductionCompletionRecorded && grid.undoSteps.last().deductionPlacement))

    @Synchronized
    fun undoOneStep() {
        if (!canUndo()) return
        ensureNotInFastFinishingMode()

        clearLastModified()
        undoManager.restoreUndo()
        if (!grid.isActive) {
            grid.isActive = true
            reopenedListeners.forEach { it() }
        }
        invalidateDeduction()
        userValueChanged()

        gridUI.invalidate()
    }

    @Synchronized
    fun redoOneStep() {
        if (!grid.isActive || !undoManager.redoPossible()) return
        ensureNotInFastFinishingMode()
        clearLastModified()
        undoManager.restoreRedo()
        if (grid.isSolved()) gridHasJustBeenSolved(grid.undoSteps.last().deductionPlacement)
        invalidateDeduction()
        userValueChanged()
        gridUI.invalidate()
    }

    @Synchronized
    fun restartGame() {
        pendingReveal?.cancel()
        pendingReveal = null
        clearUndoList()
        clearUserValues()

        grid.markInvalidChoices()
        grid.updateDuplicatedNumbersInRowOrColumn()
        grid.cells.forEach {
            it.clearPossibles()
            it.isLastModified = false
        }
        grid.selectedCell = null
        grid.isActive = true
        grid.deductionCompletionRecorded = false
        invalidateDeduction()
    }

    fun clearUndoList() {
        undoManager.clear()
    }

    fun isInFastFinishingMode(): Boolean = gameMode.isFastFinishingMode()

    @Synchronized
    internal fun addPencilsAtNewGame() {
        grid.addPossiblesAtNewGame()
        invalidateDeduction()
    }

    @Synchronized
    fun fillSingleCagesInNewGrid() {
        val singletons = grid.cages
            .filter { it.cageType == GridCageType.SINGLE && it.action == GridCageAction.ACTION_NONE }
            .associate { it.getCell(0) to it.result }
        if (grid.isCompleteAssignment(grid.cells.map { singletons[it] ?: it.userValue })) return

        for ((cell, value) in singletons) {
            cell.setUserValueIntern(value)
            cell.clearPossibles()

            if (applicationPreferences.removePencils()) {
                removePossibles(cell, false)
            }
        }
        if (singletons.isNotEmpty()) invalidateDeduction()
    }
}
