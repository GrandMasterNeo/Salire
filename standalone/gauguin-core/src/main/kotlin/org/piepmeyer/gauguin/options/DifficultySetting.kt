package org.piepmeyer.gauguin.options

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.util.Locale

@Serializable(with = DifficultySettingSerializer::class)
enum class DifficultySetting(
    val id: String,
) {
    DISCOVERY("discovery"),
    REFINEMENT("refinement"),
    IMPLEMENTATION("implementation"),
    UNIFICATION("unification"),
    MASTERY("mastery"),
    ;

    companion object {
        fun all(): Set<DifficultySetting> = entries.toSet()

        fun isApplicableToSingleSelection(difficultiesSetting: Set<DifficultySetting>): Boolean =
            difficultiesSetting == all() || difficultiesSetting.size == 1

        fun fromStoredId(id: String): DifficultySetting {
            val normalized = id.lowercase(Locale.ROOT)
            return entries.firstOrNull { it.id == normalized }
                ?: LegacyDifficultyIds.decode(normalized)
                ?: throw IllegalArgumentException("Unknown difficulty identifier: $id")
        }
    }
}

private object LegacyDifficultyIds {
    fun decode(id: String): DifficultySetting? =
        when (id) {
            "very_easy" -> DifficultySetting.DISCOVERY
            "easy" -> DifficultySetting.REFINEMENT
            "medium" -> DifficultySetting.IMPLEMENTATION
            "hard", "incorporation" -> DifficultySetting.UNIFICATION
            "very_hard", "extreme" -> DifficultySetting.MASTERY
            else -> null
        }
}

object DifficultySettingSerializer : KSerializer<DifficultySetting> {
    override val descriptor = PrimitiveSerialDescriptor("DifficultySetting", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: DifficultySetting) = encoder.encodeString(value.id)

    override fun deserialize(decoder: Decoder): DifficultySetting = DifficultySetting.fromStoredId(decoder.decodeString())
}
