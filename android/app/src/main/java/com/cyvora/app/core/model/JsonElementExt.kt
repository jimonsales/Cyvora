package com.cyvora.app.core.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

fun JsonElement?.stringOrNull(): String? =
    (this as? JsonPrimitive)?.contentOrNull

fun JsonElement?.intOrNull(): Int? =
    (this as? JsonPrimitive)?.intOrNull

fun JsonElement?.stringList(): List<String> =
    (this as? JsonArray)?.mapNotNull { it.stringOrNull() }.orEmpty()

fun JsonElement?.objectOrNull(): JsonObject? = this as? JsonObject
