package de.geosphere.congregationplaner.firestore

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Blob
import com.google.gson.JsonArray
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import java.time.Instant
import java.util.Base64

/**
 * The fields of a document from the Firebase SDK in the format of the REST API, so that the existing REST readers
 * (e.g. `optionalStringField`) apply to live listeners too (CP-217).
 */
internal fun restFields(data: Map<String, Any?>): JsonObject =
    JsonObject().apply { data.forEach { (name, value) -> add(name, restValue(value)) } }

internal fun restValue(value: Any?): JsonObject = JsonObject().apply {
    when (value) {
        null -> add("nullValue", JsonNull.INSTANCE)
        is Boolean -> addProperty("booleanValue", value)
        // The REST API transmits 64-bit integers as strings.
        is Long, is Int -> addProperty("integerValue", value.toString())
        is Double -> addProperty("doubleValue", value)
        is String -> addProperty("stringValue", value)
        is Timestamp ->
            addProperty("timestampValue", Instant.ofEpochSecond(value.seconds, value.nanoseconds.toLong()).toString())
        is Blob -> addProperty("bytesValue", Base64.getEncoder().encodeToString(value.toBytes()))
        is List<*> -> add("arrayValue", restArray(value))
        is Map<*, *> -> add("mapValue", restMap(value))
        else -> throw IllegalArgumentException("Unsupported Firestore value: ${value::class.simpleName}")
    }
}

private fun restArray(values: List<*>): JsonObject =
    JsonObject().apply { add("values", JsonArray().apply { values.forEach { add(restValue(it)) } }) }

private fun restMap(values: Map<*, *>): JsonObject = JsonObject().apply {
    add("fields", restFields(values.entries.associate { (key, value) -> key.toString() to value }))
}
