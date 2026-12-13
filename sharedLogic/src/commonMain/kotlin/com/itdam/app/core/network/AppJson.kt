package com.itdam.app.core.network

import kotlinx.serialization.json.Json

/**
 * 앱 공통 JSON 설정
 *
 * API 명세가 바뀌어 새 필드나 새 enum 값이 와도 앱이 죽지 않도록 설정
 * - ignoreUnknownKeys: 모르는 필드는 무시
 * - explicitNulls = false: null인 필드는 보내지 않고, 응답에 없는 nullable 필드는 null로 읽음
 * - coerceInputValues: 모르는 enum 값·잘못된 null은 프로퍼티 기본값으로 대체 (기본값이 있는 프로퍼티만)
 */
public val AppJson: Json =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
