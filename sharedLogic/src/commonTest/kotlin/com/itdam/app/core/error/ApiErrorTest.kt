package com.itdam.app.core.error

import com.itdam.app.core.network.AppJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class ApiErrorTest {
    @Test
    fun parsesCodeMessageAndFields() {
        val error =
            AppJson.decodeFromString<ApiError>(
                """
                {
                  "code": "VALIDATION_FAILED",
                  "message": "입력 형식 오류",
                  "fields": {"provider_token": "missing", "device_id": "missing"}
                }
                """.trimIndent(),
            )

        assertEquals("VALIDATION_FAILED", error.code)
        assertEquals("입력 형식 오류", error.message)
        assertEquals(mapOf("provider_token" to "missing", "device_id" to "missing"), error.fields)
        assertEquals(JsonObject(emptyMap()), error.details)
    }

    @Test
    fun parsesDetailsAsObject() {
        val error =
            AppJson.decodeFromString<ApiError>(
                """{"code":"SIGNUP_INCOMPLETE","message":"가입 미완료","details":{"signup_step":"consent"}}""",
            )

        assertEquals(JsonObject(mapOf("signup_step" to JsonPrimitive("consent"))), error.details)
        assertEquals(emptyMap(), error.fields)
    }

    @Test
    fun parsesDetailsWithNonStringValues() {
        val error =
            AppJson.decodeFromString<ApiError>(
                """{"code":"X","message":"m","details":{"count":3,"items":["a","b"]}}""",
            )

        assertEquals(
            3,
            error.details
                .getValue("count")
                .jsonPrimitive.int,
        )
        assertEquals(
            2,
            error.details
                .getValue("items")
                .jsonArray.size,
        )
    }

    @Test
    fun fieldsAndDetailsDefaultToEmptyWhenMissingOrNull() {
        val missing = AppJson.decodeFromString<ApiError>("""{"code":"NOT_FOUND","message":"Not Found"}""")
        val nulls =
            AppJson.decodeFromString<ApiError>(
                """{"code":"NOT_FOUND","message":"Not Found","fields":null,"details":null}""",
            )

        assertEquals(ApiError("NOT_FOUND", "Not Found"), missing)
        assertEquals(ApiError("NOT_FOUND", "Not Found"), nulls)
    }

    @Test
    fun ignoresUnknownFields() {
        val error =
            AppJson.decodeFromString<ApiError>(
                """{"code":"X","message":"m","traceId":"abc","fields":{"f":"r"}}""",
            )
        assertEquals(ApiError("X", "m", fields = mapOf("f" to "r")), error)
    }
}
