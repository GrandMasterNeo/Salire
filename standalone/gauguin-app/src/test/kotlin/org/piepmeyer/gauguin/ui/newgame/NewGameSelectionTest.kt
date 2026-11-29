package org.piepmeyer.gauguin.ui.newgame

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe
import org.piepmeyer.gauguin.InitialGridLoader
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.options.DifficultySetting
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant

class NewGameSelectionTest : FunSpec({
    test("empty or legacy multi-tier preferences require an explicit selection") {
        val classic = GameOptionsVariant.createClassic()
        val variant = GameVariant(GridSize(11, 11), classic)
        val inherited = GridVariantState(variant, GridCalculationAlgorithm.RandomGrid)
        inherited.selectedDifficulty shouldBe null
        inherited.generationRequest() shouldBe null
        val unselected = inherited.copy(variant = variant.copy(options = classic.copy(difficultiesSetting = emptySet())))
        unselected.generationRequest() shouldBe null
    }

    test("an explicit tier follows the selected generator and is never substituted") {
        val options = GameOptionsVariant.createClassic().copy(difficultiesSetting = setOf(DifficultySetting.MASTERY))
        val state = GridVariantState(GameVariant(GridSize(11, 11), options), GridCalculationAlgorithm.MergingCages)
        val request = checkNotNull(state.generationRequest())
        request.useMergingAlgorithm shouldBe true
        request.variant.options.difficultiesSetting shouldBe setOf(DifficultySetting.MASTERY)
    }

    test("a fresh startup waits for selection without generating a board") {
        val first = InitialGridLoader(tempdir()).initialGrid()
        first.isActive shouldBe false
        first.cages.isEmpty() shouldBe true
    }
})
