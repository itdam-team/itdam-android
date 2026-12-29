package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.repository.PushTokenRepository

/** 서버를 쓰지 않는 앱의 푸시 토큰 등록, 보낼 곳이 없어 아무것도 하지 않음 */
internal class FakePushTokenRepository : PushTokenRepository {
    override suspend fun registerPushToken(token: String): ApiResult<Unit> = ApiResult.Success(Unit)
}
