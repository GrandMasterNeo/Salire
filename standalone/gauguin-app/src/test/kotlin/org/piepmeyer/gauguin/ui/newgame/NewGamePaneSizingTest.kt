package org.piepmeyer.gauguin.ui.newgame

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.piepmeyer.gauguin.ui.artworkHeight
import org.piepmeyer.gauguin.ui.lunarDiameter

class NewGamePaneSizingTest : FunSpec({
    test("portrait keeps room for the difficulty rows and caps the preview at its usable width") {
        newGamePaneSizing(336, 600, 1f) shouldBe NewGamePaneSizing(false, 354)
        newGamePaneSizing(336, 900, 1f) shouldBe NewGamePaneSizing(false, 478)
    }

    test("landscape and wide windows keep the options panel bounded without consuming the preview") {
        newGamePaneSizing(620, 252, 1f) shouldBe NewGamePaneSizing(true, 272)
        newGamePaneSizing(1200, 800, 1f) shouldBe NewGamePaneSizing(true, 420)
        newGamePaneSizing(440, 250, 1f).besidePreview shouldBe false
    }

    test("pane decisions follow dp rather than physical pixel count") {
        newGamePaneSizing(672, 1200, 2f) shouldBe NewGamePaneSizing(false, 708)
        newGamePaneSizing(1240, 504, 2f) shouldBe NewGamePaneSizing(true, 545)
    }

    test("long tier labels can fall back to a single column") {
        difficultyColumns(318, 155, 8) shouldBe 2
        difficultyColumns(318, 156, 8) shouldBe 1
        difficultyColumns(264, 130, 8) shouldBe 1
    }

    test("illustration heights respond to the available width and height") {
        artworkHeight(300, 640, 112) shouldBe 108
        artworkHeight(300, 300, 112) shouldBe 72
        artworkHeight(820, 1100, 136) shouldBe 136
    }

    test("loading animation remains square and bounded in small and large board regions") {
        lunarDiameter(336, 260) shouldBe 114
        lunarDiameter(460, 700) shouldBe 128
        lunarDiameter(700, 72) shouldBe 31
    }
})
