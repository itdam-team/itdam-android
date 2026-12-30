package com.itdam.app.core.auth

import kotlinx.serialization.Serializable

/** 서버가 발급한 로그인 토큰 한 쌍, 갱신하면 둘 다 새 값으로 바뀜 */
@Serializable
public data class AuthTokens(
    public val accessToken: String,
    public val refreshToken: String,
) {
    /** 토큰 값이 로그나 오류 메시지에 남지 않도록 가림 */
    override fun toString(): String = "AuthTokens(***)"
}
