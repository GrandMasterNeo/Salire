package org.piepmeyer.gauguin.creation

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempfile
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.withTimeout
import org.piepmeyer.gauguin.creation.cage.GridSingleCageCreator
import org.piepmeyer.gauguin.game.save.SaveGame
import org.piepmeyer.gauguin.grid.GridSize
import org.piepmeyer.gauguin.math.PublicPuzzle
import org.piepmeyer.gauguin.math.PuzzleVerification
import org.piepmeyer.gauguin.math.PuzzleVerifier
import org.piepmeyer.gauguin.math.assignments
import org.piepmeyer.gauguin.options.GameOptionsVariant
import org.piepmeyer.gauguin.options.GameVariant
import kotlin.time.measureTimedValue

class PhaseOneGenerationTest :
    FunSpec({
        for (seed in 0..1) {
            test("11 by 11 positive decimal generation and save measurement for seed $seed") {
                val randomizer = SeedRandomizerMock(seed)
                val variant = GameVariant(GridSize(11, 11), GameOptionsVariant.createClassic())
                val (grid, duration) = measureTimedValue {
                    withTimeout(15_000) {
                        RandomCageGridCalculator(variant, randomizer, RandomPossibleDigitsShuffler(randomizer.random)).calculate()
                    }
                }
                val public = PublicPuzzle.fromGrid(grid)!!
                val (verification, verificationDuration) = measureTimedValue { PuzzleVerifier().verify(public) }
                val solution = (verification as PuzzleVerification.Unique).solution
                public.isComplete(solution) shouldBe true
                grid.cages.all { it.result in -PublicPuzzle.MAX_GENERATED_TARGET..PublicPuzzle.MAX_GENERATED_TARGET } shouldBe true
                grid.cages.zip(public.cages).forEach { (legacy, clue) ->
                    val expected = public.assignments(clue).map { it.toList() }.toSet()
                    val actual = GridSingleCageCreator(grid.variant, legacy).possibleCombinations.map { it.toList() }.toSet()
                    actual shouldBe expected
                }
                val file = tempfile()
                val save = SaveGame(file)
                save.save(grid) shouldBe true
                save.loadGrid()?.puzzleId shouldBe grid.puzzleId
                val blankBytes = file.length()
                grid.getCell(0).userValue = solution[0]
                grid.cells.drop(1).take(20).forEach { it.possibles = setOf(1, 2, 3) }
                save.save(grid) shouldBe true
                println("PHASE1 seed=$seed generationMs=${duration.inWholeMilliseconds} verifyMs=${verificationDuration.inWholeMilliseconds} cages=${grid.cages.size} blankBytes=$blankBytes progressBytes=${file.length()}")
            }
        }
    })
