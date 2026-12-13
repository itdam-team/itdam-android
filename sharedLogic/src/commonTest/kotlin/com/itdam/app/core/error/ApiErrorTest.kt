package com.itdam.app.core.error

import com.itdam.app.core.network.AppJson
import kotlin.test.Test
import kotlin.test.assertEquals

class ApiErrorTest {
    @Test
    fun parsesCodeMessageAndDetails() {
        val error =
            AppJson.decodeFromString<ApiError>(
                """
                {
                  "code": "VALIDATION_FAILED",
                  "message": "입력값을 확인해 주세요",
                  "details": [{"field": "phone", "reason": "형식이 올바르지 않습니다"}]
                }
                """.trimIndent(),
            )

        assertEquals("VALIDATION_FAILED", error.code)
        assertEquals("입력값을 확인해 주세요", error.message)
        assertEquals(listOf(FieldError("phone", "형식이 올바르지 않습니다")), error.details)
    }

    @Test
    fun detailsDefaultsToEmptyWhenMissingOrNull() {
        val missing = AppJson.decodeFromString<ApiError>("""{"code":"NOT_FOUND","message":"없음"}""")
        val nullDetails = AppJson.decodeFromString<ApiError>("""{"code":"NOT_FOUND","message":"없음","details":null}""")

        assertEquals(emptyList(), missing.details)
        assertEquals(emptyList(), nullDetails.details)
    }

    @Test
    fun ignoresUnknownFields() {
        val error =
            AppJson.decodeFromString<ApiError>(
                """{"code":"X","message":"m","traceId":"abc","details":[{"field":"f","reason":"r","extra":1}]}""",
            )
        assertEquals(ApiError("X", "m", listOf(FieldError("f", "r"))), error)
    }
}
