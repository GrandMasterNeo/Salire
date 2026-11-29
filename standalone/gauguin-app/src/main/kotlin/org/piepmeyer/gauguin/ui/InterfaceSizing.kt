package org.piepmeyer.gauguin.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

internal fun View.fitSystemInsets() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
        WindowInsetsCompat.CONSUMED
    }
    ViewCompat.requestApplyInsets(this)
}

internal fun artworkHeight(widthDp: Int, heightDp: Int, limitDp: Int): Int =
    minOf((widthDp * 0.36f).toInt(), (heightDp * 0.24f).toInt(), limitDp).coerceAtLeast(0)

internal fun lunarDiameter(widthDp: Int, heightDp: Int): Int =
    minOf((minOf(widthDp, heightDp) * 0.44f).toInt(), 128).coerceAtLeast(0)
