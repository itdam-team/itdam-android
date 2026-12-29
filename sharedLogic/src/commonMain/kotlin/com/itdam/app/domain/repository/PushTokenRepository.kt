package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult

/** 이 기기로 복약 · 진료 푸시를 받기 위한 토큰 등록 */
public interface PushTokenRepository {
    /** FCM에서 받은 [token]을 이 기기의 푸시 토큰으로 등록, 로그인 전이면 보내지 않고 성공으로 전달 */
    public suspend fun registerPushToken(token: String): ApiResult<Unit>
}
