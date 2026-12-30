package com.itdam.app.core.auth

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** 서버가 토큰 갱신을 거절해 로그인이 풀렸음을 앱에 알림, 직접 로그아웃 · 탈퇴한 것은 알리지 않음 */
public class SessionExpirationNotifier {
    private val mutableEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** 로그인이 풀릴 때마다 한 번씩 전달, 듣는 곳이 없을 때 풀린 것은 전달하지 않음 */
    public val events: SharedFlow<Unit> = mutableEvents.asSharedFlow()

    internal fun notifyExpired() {
        mutableEvents.tryEmit(Unit)
    }
}
