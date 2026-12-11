package com.itdam.app.core.network

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.serialization.Serializable

class AppJsonTest {

    @Serializable
    private enum class Color { RED, UNKNOWN }

    @Serializable
    private data class Sample(
        val id: Int,
        val note: String? = null,
        val color: Color = Color.UNKNOWN,
        val count: Int = 7,
    )

    @Test
    fun ignoresUnknownFields() {
        val sample = AppJson.decodeFromString<Sample>("""{"id":1,"newField":{"a":[1,2]},"color":"RED"}""")
        assertEquals(Sample(id = 1, color = Color.RED), sample)
    }

    @Test
    fun unknownEnumValueFallsBackToDefault() {
        val sample = AppJson.decodeFromString<Sample>("""{"id":1,"color":"PURPLE"}""")
        assertEquals(Color.UNKNOWN, sample.color)
    }

    @Test
    fun nullForNonNullFieldFallsBackToDefault() {
        val sample = AppJson.decodeFromString<Sample>("""{"id":1,"count":null}""")
        assertEquals(7, sample.count)
    }

    @Test
    fun missingNullableFieldIsNull() {
        val sample = AppJson.decodeFromString<Sample>("""{"id":1}""")
        assertNull(sample.note)
    }

    @Test
    fun nullFieldsAreNotEncoded() {
        val text = AppJson.encodeToString(Sample.serializer(), Sample(id = 1))
        assertFalse(text.contains("note"))
    }
}
