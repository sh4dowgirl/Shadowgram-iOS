package com.draniktt.shadowgram.td

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/** The TDLib JSON protocol is untyped, so these helpers keep the mapping code readable. */
val TdJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = false
}

fun tdRequest(type: String, block: JsonObjectBuilder.() -> Unit = {}): JsonObject = buildJsonObject {
    put("@type", type)
    block()
}

fun JsonObject.type(): String = string("@type").orEmpty()

fun JsonObject.string(key: String): String? {
    val element = this[key]
    if (element == null || element is JsonNull) return null
    return (element as? JsonPrimitive)?.contentOrNull
}

fun JsonObject.stringOr(key: String, fallback: String = ""): String = string(key) ?: fallback

fun JsonObject.long(key: String): Long? = string(key)?.toLongOrNull()

fun JsonObject.longOr(key: String, fallback: Long = 0L): Long = long(key) ?: fallback

fun JsonObject.int(key: String): Int? = long(key)?.toInt()

fun JsonObject.intOr(key: String, fallback: Int = 0): Int = int(key) ?: fallback

fun JsonObject.boolean(key: String): Boolean? = string(key)?.lowercase()?.toBooleanStrictOrNull()

fun JsonObject.booleanOr(key: String, fallback: Boolean = false): Boolean = boolean(key) ?: fallback

fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

fun JsonObject.array(key: String): JsonArray? = this[key] as? JsonArray

fun JsonObject.objects(key: String): List<JsonObject> =
    array(key)?.mapNotNull { it as? JsonObject } ?: emptyList()

fun JsonObject.longs(key: String): List<Long> =
    array(key)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.toLongOrNull() } ?: emptyList()

fun JsonObject.ints(key: String): List<Int> =
    array(key)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.toIntOrNull() } ?: emptyList()

fun JsonObject.strings(key: String): List<String> =
    array(key)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()

/** Nested value by a dotted path, e.g. `"small.file.id"`. */
fun JsonObject.path(path: String): JsonElement? = path.split('.').fold(this as JsonElement?) { current, part ->
    (current as? JsonObject)?.get(part)
}

fun JsonObject.pathLong(path: String): Long? = (path(path) as? JsonPrimitive)?.contentOrNull?.toLongOrNull()

fun JsonObject.pathString(path: String): String? = (path(path) as? JsonPrimitive)?.contentOrNull

fun jsonArrayOf(vararg values: Long) = kotlinx.serialization.json.buildJsonArray {
    values.forEach { add(it) }
}
