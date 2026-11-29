package org.piepmeyer.gauguin.ui.newgame

internal data class NewGamePaneSizing(val besidePreview: Boolean, val fixedPaneSize: Int)

internal fun newGamePaneSizing(width: Int, availableHeight: Int, density: Float): NewGamePaneSizing {
    val widthDp = width / density
    val heightDp = availableHeight / density
    if (widthDp >= 720 || (widthDp >= 474 && widthDp > heightDp * 1.15f)) {
        return NewGamePaneSizing(true, (width * 0.44f).toInt().coerceIn((224 * density).toInt(), (420 * density).toInt()))
    }

    val optionsBudget = minOf((246 * density).toInt(), (availableHeight * 0.51f).toInt())
    val previewBudget = minOf(width + (142 * density).toInt(), availableHeight - optionsBudget)
    return NewGamePaneSizing(false, previewBudget.coerceAtLeast(0))
}
