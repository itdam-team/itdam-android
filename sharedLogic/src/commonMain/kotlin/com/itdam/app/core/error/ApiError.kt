package com.itdam.app.core.error

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * 서버 공통 에러 형식 {code, message, fields?, details?}
 *
 * @param fields 입력 칸별 실패 이유, 칸 이름 → 이유 (예: "provider_token" → "missing")
 * @param details 코드별 추가 정보, 내용은 code마다 다르므로 그 API를 쓰는 쪽에서 해석
 */
@Serializable
public data class ApiError(
    public val code: String,
    public val message: String,
    public val fields: Map<String, String> = emptyMap(),
    public val details: JsonObject = EMPTY_DETAILS,
) {
    public companion object {
        /** 에러 응답 본문이 공통 형식이 아닐 때 쓰는 대체 코드의 접두사 (예: HTTP_502) */
        public const val FALLBACK_CODE_PREFIX: String = "HTTP_"

        /** 없거나 본인 것이 아닌 기록을 조회하거나 고칠 때의 코드 */
        public const val NOT_FOUND: String = "NOT_FOUND"

        /** 등록한 약 묶음이 있는데 지금 먹는 약이 없다고 저장할 때의 코드 */
        public const val BUNDLES_EXIST: String = "BUNDLES_EXIST"

        /** 오늘보다 지난 날짜라 진료 일정을 저장할 수 없음 */
        public const val PAST_DATE: String = "PAST_DATE"

        private val EMPTY_DETAILS: JsonObject = JsonObject(emptyMap())

        public fun fallback(httpStatus: Int): ApiError = ApiError(code = "$FALLBACK_CODE_PREFIX$httpStatus", message = "")
    }
}
