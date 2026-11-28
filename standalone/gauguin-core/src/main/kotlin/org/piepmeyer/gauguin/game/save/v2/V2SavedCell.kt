package org.piepmeyer.gauguin.game.save.v2

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class V2SavedCell(
    val cellNumber: Int,
    val row: Int,
    val column: Int,
    val userValue: Int,
    val possibles: Set<Int>,
    @SerialName("value") private val legacyValue: JsonElement? = null,
)
