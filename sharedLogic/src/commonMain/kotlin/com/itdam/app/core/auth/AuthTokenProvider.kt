package com.itdam.app.core.auth

/**
 * HttpClient가 요청에 붙일 토큰을 얻는 창구.
 *
 * TODO(auth): 구현은 토큰 방식(백엔드 답 대기)이 정해진 뒤 TokenStore + 재발급 API로 만든다.
 *  구현이 Koin에 등록되기 전까지 HttpClient는 인증 헤더 없이 동작한다.
 */
public interface AuthTokenProvider {
    /** 현재 access token. 로그인 전이면 null. */
    public suspend fun accessToken(): String?

    /** 401을 받았을 때 호출된다. 새 access token을 돌려주고, 재발급에 실패하면 null. */
    public suspend fun refreshAccessToken(): String?
}
