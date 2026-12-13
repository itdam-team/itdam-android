package com.itdam.app.core.auth

/**
 * 로그인 토큰 보관소
 *
 * TODO(auth): 구현은 토큰 방식이 정해진 뒤 플랫폼별 암호화 저장소로 구현
 *  (Android: Keystore 기반 암호화 저장소, iOS: Keychain)
 */
public interface TokenStore {
    public suspend fun getAccessToken(): String?

    public suspend fun getRefreshToken(): String?

    public suspend fun save(
        accessToken: String,
        refreshToken: String?,
    )

    public suspend fun clear()
}
