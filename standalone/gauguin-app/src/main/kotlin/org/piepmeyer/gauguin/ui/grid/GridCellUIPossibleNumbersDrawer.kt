package org.piepmeyer.gauguin.ui.grid

import android.graphics.Canvas
import android.graphics.Paint
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.withTranslation
import androidx.core.text.inSpans
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.piepmeyer.gauguin.options.GameVariant
import org.piepmeyer.gauguin.options.NumeralSystem
import org.piepmeyer.gauguin.preferences.ApplicationPreferences

class GridCellUIPossibleNumbersDrawer(
    private val cellUI: GridCellUI,
    private val paintHolder: GridPaintHolder,
) : KoinComponent {
    private val applicationPreferences: ApplicationPreferences by inject()
    private val cell = cellUI.cell

    fun drawPossibleNumbers(
        canvas: Canvas,
        variant: GameVariant,
        invalidPossibles: List<Int>,
        cellSize: Pair<Float, Float>,
        layoutDetails: GridLayoutDetails,
        fastFinishMode: Boolean,
        numeralSystem: NumeralSystem,
    ) {
        if (cell.possibles.isEmpty()) return

        val possiblesPaint = paintHolder.possiblesPaint(cell, fastFinishMode)

        if (variant.possibleDigits.size <= 9 && variant.possibleDigits.max() <= 9 && applicationPreferences.show3x3Pencils) {
            drawPossibleNumbersWithFixedGrid(canvas, cellSize, variant, possiblesPaint, invalidPossibles, layoutDetails, numeralSystem)
        } else {
            drawPossibleNumbersDynamically(canvas, cellSize, possiblesPaint, invalidPossibles, layoutDetails, numeralSystem)
        }
    }

    private fun drawPossibleNumbersDynamically(
        canvas: Canvas,
        cellSize: Pair<Float, Float>,
        paint: TextPaint,
        invalidPossibles: List<Int>,
        layoutDetails: GridLayoutDetails,
        numeralSystem: NumeralSystem,
    ) {
        val possiblesLines = adaptTextSize(paint, invalidPossibles, cellSize, layoutDetails, numeralSystem)

        drawPossiblesLines(paint, possiblesLines, canvas, layoutDetails, cellSize)
    }

    private fun drawPossiblesLines(
        paint: TextPaint,
        possiblesLines: List<SpannableStringBuilder>,
        canvas: Canvas,
        layoutDetails: GridLayoutDetails,
        cellSize: Pair<Float, Float>,
    ) {
        var index = 0
        val metrics = paint.fontMetricsInt
        val lineHeight = -metrics.ascent + metrics.leading + metrics.descent

        possiblesLines.forEach {
            if (it.isNotEmpty()) {
                val staticLayout: StaticLayout =
                    StaticLayout.Builder
                        .obtain(it, 0, it.length, paint, (cellSize.first - 2 * layoutDetails.possibleNumbersMarginX()).toInt().coerceAtLeast(1))
                        .setIncludePad(false)
                        .build()

                canvas.withTranslation(
                    cellUI.westPixel + layoutDetails.possibleNumbersMarginX(),
                    cellUI.northPixel + cellSize.second - layoutDetails.possibleNumbersMarginY() - lineHeight * (index + 1),
                ) {
                    staticLayout.draw(this)
                }
            }
            index++
        }
    }

    private fun adaptTextSize(
        paint: Paint,
        invalidPossibles: List<Int>,
        cellSize: Pair<Float, Float>,
        layoutDetails: GridLayoutDetails,
        numeralSystem: NumeralSystem,
    ): List<SpannableStringBuilder> {
        val averageLengthOfCell = (cellSize.first + cellSize.second) / 2

        // Keep the upper part of a cell available for the cage clue.
        for (textDivider in listOf(4f, 4.5f, 5f, 5.5f, 6f, 7f, 8f)) {
            paint.textSize = averageLengthOfCell / textDivider * layoutDetails.textScale
            val possiblesLines =
                calculatePossibleLines(
                    paint,
                    invalidPossibles,
                    cellSize,
                    layoutDetails,
                    numeralSystem,
                )

            val metrics = paint.fontMetricsInt
            val lineHeight = metrics.descent - metrics.ascent
            if (possiblesLines.size * lineHeight <= cellSize.second * 0.64f) {
                return possiblesLines
            }
        }

        paint.textSize = averageLengthOfCell / 9f * layoutDetails.textScale
        return calculatePossibleLines(paint, invalidPossibles, cellSize, layoutDetails, numeralSystem)
    }

    private fun calculatePossibleLines(
        paint: Paint,
        invalidPossibles: List<Int>,
        cellSize: Pair<Float, Float>,
        layoutDetails: GridLayoutDetails,
        numeralSystem: NumeralSystem,
    ): List<SpannableStringBuilder> {
        val availableWidth = (cellSize.first - 2 * layoutDetails.possibleNumbersMarginX()).coerceAtLeast(1f)
        val lines = mutableListOf<SpannableStringBuilder>()
        var current = mutableSetOf<Int>()
        for (digit in cell.possibles.sorted()) {
            val candidate = getPossiblesLineText(layoutDetails, numeralSystem, current + digit, invalidPossibles)
            if (current.isNotEmpty() && paint.measureText(candidate.toString()) > availableWidth) {
                lines += getPossiblesLineText(layoutDetails, numeralSystem, current, invalidPossibles)
                current = mutableSetOf()
            }
            current.add(digit)
        }
        if (current.isNotEmpty()) lines += getPossiblesLineText(layoutDetails, numeralSystem, current, invalidPossibles)
        return lines
    }

    private fun drawPossibleNumbersWithFixedGrid(
        canvas: Canvas,
        cellSize: Pair<Float, Float>,
        variant: GameVariant,
        paint: TextPaint,
        invalidPossibles: List<Int>,
        layoutDetails: GridLayoutDetails,
        numeralSystem: NumeralSystem,
    ) {
        paint.textSize = layoutDetails.averageLengthOfCell() / 4.75f * layoutDetails.textScale
        val xOffset = layoutDetails.possibleNumbersMarginX() * 2

        val yOffset =
            if (variant.possibleDigits.size <= 6) {
                layoutDetails.yOffsetUpToSixValues()
            } else {
                layoutDetails.yOffsetFromSevenOn()
            }

        val yOffsetPerRow =
            if (variant.possibleDigits.size <= 6) {
                layoutDetails.possiblesFixedGridDistanceYUpToSixValues()
            } else {
                layoutDetails.possiblesFixedGridDistanceYFromSevenValuesOn()
            }

        val digits: MutableList<Int?> = variant.possibleDigits.toMutableList()

        if (variant.options.digitSetting.zeroOnKeyPadShouldBePlacedAtLast()) {
            digits.remove(0)

            while ((digits.size.mod(3)) != 2) {
                digits.add(digits.size, null)
            }

            digits.add(digits.size, 0)
        }

        for (possible in cell.possibles) {
            val index = digits.indexOf(possible)

            val regularPaintColor = paint.color

            val spannableStringBuilder = getPossiblesLineText(layoutDetails, numeralSystem, setOf(possible), invalidPossibles)

            val staticLayout: StaticLayout =
                StaticLayout.Builder
                    .obtain(spannableStringBuilder, 0, spannableStringBuilder.length, paint, cellSize.first.toInt())
                    .build()

            canvas.withTranslation(
                cellUI.westPixel + xOffset + index % 3 * layoutDetails.possiblesFixedGridDistanceX(),
                cellUI.northPixel + yOffset + index / 3 * yOffsetPerRow,
            ) {
                staticLayout.draw(this)
            }

            if (possible in invalidPossibles) {
                paint.color = regularPaintColor
            }
        }
    }

    private fun getPossiblesLineText(
        layoutDetails: GridLayoutDetails,
        numeralSystem: NumeralSystem,
        possibles: Set<Int>,
        invalidPossibles: List<Int>,
    ): SpannableStringBuilder {
        val stringBuilder =
            SpannableStringBuilder()

        var first = true

        possibles.forEach { possible ->
            if (!first) {
                stringBuilder.append("|")
            }

            appendPossible(stringBuilder, layoutDetails, numeralSystem, possible, possible in invalidPossibles)

            first = false
        }

        return stringBuilder
    }

    private fun appendPossible(
        stringBuilder: SpannableStringBuilder,
        layoutDetails: GridLayoutDetails,
        numeralSystem: NumeralSystem,
        possible: Int,
        invalidPossible: Boolean,
    ) {
        if (invalidPossible) {
            appendInvalidPossible(stringBuilder, layoutDetails, numeralSystem, possible)
        } else {
            stringBuilder.append(numeralSystem.displayableString(possible))
        }
    }

    private fun appendInvalidPossible(
        stringBuilder: SpannableStringBuilder,
        layoutDetails: GridLayoutDetails,
        numeralSystem: NumeralSystem,
        possible: Int,
    ): SpannableStringBuilder {
        val framePaint = paintHolder.invalidPossiblesFramePaint()
        framePaint.strokeWidth = layoutDetails.possibleNumbersInvalidStrokeWidth()

        stringBuilder.inSpans(
            InvalidPossibleSpan(
                paintHolder.invalidPossiblePaint(),
                paintHolder.invalidPossibleBackgroundPaint(),
                framePaint,
                layoutDetails.possibleNumbersInvalidCornerRadius(),
            ),
        ) {
            stringBuilder.append(numeralSystem.displayableString(possible))
        }

        return stringBuilder
    }
}
