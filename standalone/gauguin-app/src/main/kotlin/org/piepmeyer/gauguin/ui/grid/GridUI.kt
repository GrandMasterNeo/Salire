package org.piepmeyer.gauguin.ui.grid

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.View.OnTouchListener
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.component.KoinComponent
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.grid.Grid
import org.piepmeyer.gauguin.grid.GridCell
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.grid.GridView
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant
import org.piepmeyer.gauguin.ui.ActivityUtils
import kotlin.math.min
import kotlin.math.roundToInt

private val logger = KotlinLogging.logger {}

class GridUI :
    View,
    OnTouchListener,
    GridView,
    KoinComponent {
    private val gridUiInjectionStrategy: GridUiInjectionStrategy = GridUiInjectionFactory.createStreategy(this)

    private val cells = mutableListOf<GridCellUI>()
    private val cages = mutableListOf<GridCageUI>()

    var isSelectorShown = false
    var cellLastTouched: GridCell? = null
        private set

    private var cellSize: Pair<Int, Int> = Pair(1, 1)

    override var grid =
        Grid(
            GameVariant(
                GridSize(5, 5),
                GameOptionsVariant.createClassic(),
            ),
        )
        set(value) {
            field = value
            cellLastTouched = null
            rebuildCellsFromGrid()
            updateSizing()
            requestLayout()
            invalidate()
        }

    fun clearPreviewGrid() {
        if (grid.cages.isNotEmpty()) grid = Grid(grid.variant)
    }

    private var paintHolder = GridPaintHolder(this, context)
    private lateinit var layoutDetails: GridLayoutDetails
    var isPreviewMode = false
    internal var boardVerticalBias = 0.5f
    var hideCageText = false
    private val maximumCellSizeInDP = gridUiInjectionStrategy.maximumCellSizeInDP()

    private var padding = Pair(0, 0)

    constructor(context: Context?) : super(context) {
        initGridView()
    }

    constructor(context: Context?, attrs: AttributeSet?) : super(context, attrs) {
        initGridView()
    }

    constructor(context: Context?, attrs: AttributeSet?, defStyle: Int) : super(
        context,
        attrs,
        defStyle,
    ) {
        initGridView()
    }

    private fun initGridView() {
        setOnTouchListener(this)
        isFocusable = true
        isFocusableInTouchMode = true
    }

    fun updateTheme(activityUtils: ActivityUtils) {
        updateTheme(activityUtils.usePlainBlackBackground(context))
    }

    fun updateTheme(usePlainBlackBackground: Boolean? = false) {
        paintHolder = GridPaintHolder(this, context, usePlainBlackBackground)
        rebuildCellsFromGrid()

        this.invalidate()
    }

    fun reCreate() {
        if (grid.gridSize.amountOfNumbers < 2) {
            return
        }
        rebuildCellsFromGrid()
        isSelectorShown = false
    }

    fun rebuildCellsFromGrid() {
        cells.clear()
        for (cell in grid.cells) {
            cells.add(GridCellUI(cell, paintHolder))
        }

        cages.clear()
        for (cage in grid.cages) {
            cages.add(GridCageUI(this, cage, paintHolder, gridUiInjectionStrategy.showOperators(), gridUiInjectionStrategy.numeralSystem()))
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val horizontalPadding = paddingLeft + paddingRight
        val verticalPadding = paddingTop + paddingBottom
        val maxWidth = min(boardLimitPx(), grid.gridSize.width * cellLimitPx()) + horizontalPadding
        val maxHeight = min(boardLimitPx(), grid.gridSize.height * cellLimitPx()) + verticalPadding
        val cell = fitBoard(
            constrainedSpan(widthMeasureSpec, maxWidth),
            constrainedSpan(heightMeasureSpec, maxHeight),
        )
        setMeasuredDimension(
            resolveSize(cell * grid.gridSize.width + horizontalPadding, widthMeasureSpec),
            resolveSize(cell * grid.gridSize.height + verticalPadding, heightMeasureSpec),
        )
    }

    private fun constrainedSpan(spec: Int, maximum: Int): Int =
        if (MeasureSpec.getMode(spec) == MeasureSpec.UNSPECIFIED) maximum else MeasureSpec.getSize(spec)

    private fun boardLimitPx() =
        ((if (isPreviewMode) 480 else 540) * resources.displayMetrics.density).toInt()

    private fun cellLimitPx() = (maximumCellSizeInDP * resources.displayMetrics.density).toInt()

    private fun fitBoard(width: Int, height: Int) = squareCellPixels(
        width - paddingLeft - paddingRight,
        height - paddingTop - paddingBottom,
        grid.gridSize.width,
        grid.gridSize.height,
        cellLimitPx(),
        boardLimitPx(),
    )

    override fun onSizeChanged(
        w: Int,
        h: Int,
        oldw: Int,
        oldh: Int,
    ) {
        super.onSizeChanged(w, h, oldw, oldh)

        logger.info { "onSizeChanged: $w x $h" }

        updateSizing()
    }

    override fun onLayout(
        changed: Boolean,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
    ) {
        super.onLayout(changed, left, top, right, bottom)

        logger.info { "onLayout: $left $top $right $bottom" }

        updateSizing()
    }

    private fun updateSizing() {
        val side = fitBoard(measuredWidth, measuredHeight)
        cellSize = side to side
        padding = Pair(
            paddingLeft + (measuredWidth - paddingLeft - paddingRight - side * grid.gridSize.width) / 2,
            paddingTop + ((measuredHeight - paddingTop - paddingBottom - side * grid.gridSize.height) * boardVerticalBias).roundToInt(),
        )

        layoutDetails =
            GridLayoutDetails(
                cellSizeFloat(),
                paintHolder,
                gridUiInjectionStrategy.useBroaderCageFrames(),
                boardTextScale(resources.configuration.fontScale),
            )
    }

    override fun onDraw(canvas: Canvas) {
        if (cellSize.first == 0 || grid.cages.isEmpty()) return
        canvas.drawRoundRect(
            padding.first.toFloat(),
            padding.second.toFloat(),
            padding.first.toFloat() + cellSize.first * grid.gridSize.width,
            padding.second.toFloat() + cellSize.second * grid.gridSize.height,
            layoutDetails.gridPaintRadius(),
            layoutDetails.gridPaintRadius(),
            paintHolder.backgroundPaint(),
        )

        val cellSize = cellSizeFloat()
        val showBadMaths = gridUiInjectionStrategy.showBadMaths()
        val fastFinishMode = gridUiInjectionStrategy.isInFastFinishingMode()
        val numeralSystem = gridUiInjectionStrategy.numeralSystem()
        val markDuplicatedInRowOrColumn = gridUiInjectionStrategy.markDuplicatedInRowOrColumn()

        cells.forEach {
            it.onDraw(canvas, this, cellSize, padding, layoutDetails, fastFinishMode, showBadMaths, markDuplicatedInRowOrColumn)
        }

        cages.forEach {
            it.drawCageForeground(canvas, cellSize, padding, layoutDetails, showBadMaths)
        }

        cells.forEach {
            it.onDrawForeground(canvas, cellSize, this, padding, layoutDetails, fastFinishMode, numeralSystem, markDuplicatedInRowOrColumn)
        }

        if (!hideCageText) {
            cages.forEach {
                it.drawCageText(canvas, cellSize, layoutDetails, showBadMaths, markDuplicatedInRowOrColumn, fastFinishMode)
            }
        }

    }

    private fun cellSizeFloat(): Pair<Float, Float> = Pair(cellSize.first.toFloat(), cellSize.second.toFloat())

    override fun onTouch(
        arg0: View,
        event: MotionEvent,
    ): Boolean {
        if (event.action != MotionEvent.ACTION_DOWN) {
            return false
        }
        if (!grid.isActive) {
            return false
        }

        cellLastTouched = getCell(event)

        cellLastTouched?.let {
            isSelectorShown = true
            gridUiInjectionStrategy.cellClicked(it)
        }

        return false
    }

    private fun getCell(event: MotionEvent): GridCell? {
        if (cellSize.first == 0) return null
        val x = event.x - padding.first
        val y = event.y - padding.second

        if (x < 0 || y < 0) {
            return null
        }

        val row = (y / cellSize.second).toInt()
        if (row > grid.gridSize.height - 1) {
            return null
        }

        val col = (x / cellSize.first).toInt()
        if (col > grid.gridSize.width - 1) {
            return null
        }

        return grid.getCellAt(row, col)
    }

}
