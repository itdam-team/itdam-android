package com.itdam.app.platform

import com.kakao.sdk.auth.TokenManageable
import com.kakao.sdk.auth.model.OAuthToken

/**
 * 카카오 SDK의 토큰을 메모리에만 보관, 서버 로그인에 한 번만 쓰므로 휴대폰에 저장하지 않음
 * SDK의 기본 보관은 휴대폰에 저장해, 토큰을 지우기 전에 앱이 꺼지면 남음
 */
internal class MemoryKakaoTokenManager : TokenManageable {
    // SDK가 통신하는 스레드와 화면 스레드에서 함께 읽고 씀
    @Volatile
    private var token: OAuthToken? = null

    override fun getToken(): OAuthToken? = token

    override fun setToken(token: OAuthToken) {
        this.token = token
    }

    override fun clear() {
        token = null
    }
}
