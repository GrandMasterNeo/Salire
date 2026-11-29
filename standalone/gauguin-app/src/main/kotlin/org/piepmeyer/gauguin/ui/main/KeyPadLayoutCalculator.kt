package org.piepmeyer.gauguin.ui.main

internal data class KeyPadLayout(val columns: Int, val keyWidth: Int, val keyHeight: Int, val gap: Int)

internal fun keyPadLayout(widthDp: Int, heightDp: Int, digitCount: Int, landscape: Boolean): KeyPadLayout {
    val gap = 4
    val available = if (landscape) minOf((widthDp * 0.40f).toInt(), 360) else minOf(widthDp - 24, 420)
    val preferred = if (landscape) {
        if (heightDp < 440) 4 else 3
    } else {
        if (digitCount <= 6) digitCount else (digitCount + 1) / 2
    }
    val columns = minOf(digitCount, preferred, (available + gap) / (48 + gap)).coerceAtLeast(1)
    val width = ((available - (columns - 1) * gap) / columns).coerceIn(48, 64)
    val height = if (landscape || heightDp < 620) 48 else 52
    return KeyPadLayout(columns, width, height, gap)
}
