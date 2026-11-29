package org.piepmeyer.gauguin.ui.newgame

import android.content.Context
import android.util.AttributeSet
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.core.view.children
import kotlin.math.ceil
import kotlin.math.roundToInt

internal fun difficultyColumns(usableWidth: Int, longestLabel: Int, gap: Int) =
    if (usableWidth >= 2 * longestLabel + gap) 2 else 1

/** Keeps the radio group behavior while showing the same ordered choices in one or two columns. */
class DifficultyRadioGroup(context: Context, attrs: AttributeSet?) : RadioGroup(context, attrs) {
    private val gap = (8 * resources.displayMetrics.density).roundToInt()
    private var columns = 1

    private fun choices() = children.filterIsInstance<RadioButton>().filter { it.visibility != GONE }.toList()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val choices = choices()
        val preferred = choices.maxOfOrNull { choice ->
            val label = choice.text.lines().maxOf { choice.paint.measureText(it) }
            ceil(label).toInt() + choice.compoundPaddingLeft + choice.compoundPaddingRight + gap
        } ?: 0
        val requested = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) preferred
        else MeasureSpec.getSize(widthMeasureSpec)
        val available = (requested - paddingLeft - paddingRight).coerceAtLeast(0)
        columns = difficultyColumns(available, preferred, gap)
        val columnWidth = ((available - (columns - 1) * gap) / columns).coerceAtLeast(0)
        val widthSpec = MeasureSpec.makeMeasureSpec(columnWidth, MeasureSpec.EXACTLY)
        val heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        choices.forEach { it.measure(widthSpec, heightSpec) }
        val height = paddingTop + paddingBottom + choices.chunked(columns).sumOf { row -> row.maxOf { it.measuredHeight } }
        setMeasuredDimension(resolveSize(requested, widthMeasureSpec), resolveSize(height, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        var y = paddingTop
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        for (row in choices().chunked(columns)) {
            row.forEachIndexed { column, choice ->
                val offset = column * (choice.measuredWidth + gap)
                val x = if (rtl) width - paddingRight - choice.measuredWidth - offset else paddingLeft + offset
                choice.layout(x, y, x + choice.measuredWidth, y + choice.measuredHeight)
            }
            y += row.maxOf { it.measuredHeight }
        }
    }
}
