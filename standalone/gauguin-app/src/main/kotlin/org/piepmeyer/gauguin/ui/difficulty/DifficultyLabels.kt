package org.piepmeyer.gauguin.ui.difficulty

import androidx.annotation.StringRes
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.options.DifficultySetting

@StringRes
internal fun DifficultySetting.difficultyLabel(): Int = when (this) {
    DifficultySetting.DISCOVERY -> R.string.game_setting_difficulty_discovery
    DifficultySetting.REFINEMENT -> R.string.game_setting_difficulty_refinement
    DifficultySetting.IMPLEMENTATION -> R.string.game_setting_difficulty_implementation
    DifficultySetting.UNIFICATION -> R.string.game_setting_difficulty_unification
    DifficultySetting.MASTERY -> R.string.game_setting_difficulty_mastery
}
