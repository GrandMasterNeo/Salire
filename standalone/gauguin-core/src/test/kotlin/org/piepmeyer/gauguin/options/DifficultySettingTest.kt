package org.piepmeyer.gauguin.options

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json

class DifficultySettingTest :
    FunSpec({
        test("only five canonical tiers are serialized in ascending order") {
            DifficultySetting.entries.map { Json.encodeToString(DifficultySettingSerializer, it) } shouldBe
                listOf("\"discovery\"", "\"refinement\"", "\"implementation\"", "\"unification\"", "\"mastery\"")
        }

        test("saved difficulty identifiers migrate to their original tier") {
            val aliases =
                mapOf(
                    "VERY_EASY" to DifficultySetting.DISCOVERY,
                    "EASY" to DifficultySetting.REFINEMENT,
                    "MEDIUM" to DifficultySetting.IMPLEMENTATION,
                    "HARD" to DifficultySetting.UNIFICATION,
                    "Incorporation" to DifficultySetting.UNIFICATION,
                    "VERY_HARD" to DifficultySetting.MASTERY,
                    "EXTREME" to DifficultySetting.MASTERY,
                )
            for ((oldId, tier) in aliases) {
                Json.decodeFromString<DifficultySetting>("\"$oldId\"") shouldBe tier
                Json.decodeFromString<DifficultySetting>(Json.encodeToString(DifficultySettingSerializer, tier)) shouldBe tier
            }
        }

        test("random difficulty is a selection over the five tiers") {
            DifficultySetting.isApplicableToSingleSelection(DifficultySetting.all()) shouldBe true
            shouldThrow<IllegalArgumentException> { DifficultySetting.fromStoredId("random") }
        }
    })
