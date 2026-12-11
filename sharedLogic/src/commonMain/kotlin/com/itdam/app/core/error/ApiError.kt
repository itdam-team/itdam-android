package com.itdam.app.core.error

import kotlinx.serialization.Serializable

/** 서버 공통 에러 형식 {code, message, details}. */
@Serializable
public data class ApiError(
    public val code: String,
    public val message: String,
    public val details: List<FieldError> = emptyList(),
) {
    public companion object {
        /** 에러 응답 본문이 공통 형식이 아닐 때 쓰는 대체 코드의 접두사. 예: HTTP_502 */
        public const val FALLBACK_CODE_PREFIX: String = "HTTP_"

        public fun fallback(httpStatus: Int): ApiError =
            ApiError(code = "$FALLBACK_CODE_PREFIX$httpStatus", message = "")
    }
}

/** 입력값 검증 실패 항목. */
@Serializable
public data class FieldError(
    public val field: String,
    public val reason: String,
)
