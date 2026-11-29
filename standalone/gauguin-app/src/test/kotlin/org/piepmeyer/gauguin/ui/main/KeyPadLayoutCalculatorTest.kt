package org.piepmeyer.gauguin.ui.main

import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe

class KeyPadLayoutCalculatorTest : FunSpec({
    context("the keypad fits and preserves a 48 dp touch target") {
        withData(
            Viewport(300, 480, 7, false, 4),
            Viewport(320, 568, 11, false, 5),
            Viewport(360, 720, 10, false, 5),
            Viewport(320, 640, 3, false, 3),
            Viewport(600, 960, 9, false, 5),
            Viewport(840, 1120, 11, false, 6),
            Viewport(640, 360, 11, true, 4),
            Viewport(1000, 600, 5, true, 3),
        ) { (width, height, digits, landscape, columns) ->
            val key = keyPadLayout(width, height, digits, landscape)
            key.columns shouldBe columns
            (key.keyWidth in 48..64 && key.keyHeight in 48..52) shouldBe true
            val total = key.columns * key.keyWidth + (key.columns - 1) * key.gap
            val available = if (landscape) minOf((width * 0.40f).toInt(), 360) else minOf(width - 24, 420)
            (total <= available) shouldBe true
        }
    }
})

private data class Viewport(val width: Int, val height: Int, val digits: Int, val landscape: Boolean, val columns: Int)
