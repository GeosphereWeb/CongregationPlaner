package de.geosphere.congregationplaner.firestore

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Blob
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RestValuesTest {
    @Test
    fun `sdk values become rest values the existing readers understand`() {
        val fields = restFields(
            mapOf(
                "name" to "Berlin",
                "count" to 12L,
                "active" to true,
                "missing" to null,
                "numbers" to listOf(1L, 2L),
                "names" to mapOf("a" to "x"),
            ),
        )

        assertEquals("Berlin", fields.optionalStringField("name"))
        assertEquals(12, fields.optionalIntField("count"))
        assertEquals(true, fields.optionalBooleanField("active"))
        assertEquals(null, fields.optionalStringField("missing"))
        assertEquals(listOf(1, 2), fields.intArrayField("numbers"))
        assertEquals(mapOf("a" to "x"), fields.stringMapField("names"))
    }

    @Test
    fun `timestamps doubles and bytes use the rest encodings`() {
        assertEquals(
            """{"timestampValue":"2025-12-03T10:15:30.000000500Z"}""",
            restValue(Timestamp(1_764_756_930L, 500)).toString(),
        )
        assertEquals("""{"doubleValue":1.5}""", restValue(1.5).toString())
        assertEquals("""{"bytesValue":"AQI="}""", restValue(Blob.fromBytes(byteArrayOf(1, 2))).toString())
    }

    @Test
    fun `unknown value types are rejected instead of silently dropped`() {
        assertFailsWith<IllegalArgumentException> { restValue(Any()) }
    }
}
