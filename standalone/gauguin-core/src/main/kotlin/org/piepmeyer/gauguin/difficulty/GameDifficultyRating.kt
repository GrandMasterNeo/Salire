package org.piepmeyer.gauguin.difficulty

import kotlinx.serialization.Serializable
import org.piepmeyer.gauguin.options.DifficultySetting

@Serializable
data class GameDifficultyRating(
    val variant: GameDifficultyVariant,
    val thresholdRefinement: Double,
    val thresholdImplementation: Double,
    val thresholdUnification: Double,
    val thresholdMastery: Double,
) {
    fun threshold(difficulty: DifficultySetting): Double =
        when (difficulty) {
            DifficultySetting.REFINEMENT -> thresholdRefinement
            DifficultySetting.IMPLEMENTATION -> thresholdImplementation
            DifficultySetting.UNIFICATION -> thresholdUnification
            DifficultySetting.MASTERY -> thresholdMastery
            else -> throw IllegalArgumentException("Threshold of difficulty $difficulty is not implemented.")
        }

    fun getDifficulty(difficultyValue: Double): DifficultySetting {
        if (difficultyValue >= thresholdMastery) {
            return DifficultySetting.MASTERY
        }
        if (difficultyValue >= thresholdUnification) {
            return DifficultySetting.UNIFICATION
        }
        if (difficultyValue >= thresholdImplementation) {
            return DifficultySetting.IMPLEMENTATION
        }
        return if (difficultyValue >= thresholdRefinement) {
            DifficultySetting.REFINEMENT
        } else {
            DifficultySetting.DISCOVERY
        }
    }
}
