package org.piepmeyer.gauguin.game.save

import org.piepmeyer.gauguin.options.DifficultySetting

enum class SavedDifficultySetting {
    ANY,
    VERY_EASY,
    EASY,
    MEDIUM,
    HARD,
    EXTREME, ;

    fun toDifficultySetting(): Set<DifficultySetting> =
        if (this == ANY) DifficultySetting.all() else setOf(DifficultySetting.fromStoredId(name))
}
