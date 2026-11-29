package org.piepmeyer.gauguin.ui.grid

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class BoardFitTest : FunSpec({
    test("compact and split windows preserve square cells and fit the view") {
        squareCellPixels(308, 514, 11, 11, 72, 540) shouldBe 28
        squareCellPixels(608, 245, 11, 11, 72, 540) shouldBe 22
        squareCellPixels(234, 355, 7, 11, 72, 540) shouldBe 32
        squareCellPixels(308, 0, 11, 11, 72, 540) shouldBe 0
    }

    test("large viewports honor distinct board and preview caps and the cell preference") {
        squareCellPixels(820, 760, 11, 11, 72, 540) shouldBe 49
        squareCellPixels(820, 760, 11, 11, 72, 480) shouldBe 43
        squareCellPixels(820, 760, 3, 3, 72, 540) shouldBe 72
        squareCellPixels(1640, 1520, 11, 11, 144, 1080) shouldBe 98
    }

    test("canvas text follows font scaling within cell bounds") {
        boardTextScale(0.8f) shouldBe 0.75f
        boardTextScale(1f) shouldBe 0.85f
        boardTextScale(1.2f) shouldBe 1f
        boardTextScale(2f) shouldBe 1f
    }
})
