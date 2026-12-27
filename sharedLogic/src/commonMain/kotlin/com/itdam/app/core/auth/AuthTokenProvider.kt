package com.itdam.app.core.auth

/** HttpClient가 요청에 붙일 토큰을 얻는 창구 */
public interface AuthTokenProvider {
    /** 현재 액세스 토큰, 로그인 전이면 null */
    public suspend fun accessToken(): String?

    /**
     * 서버가 [rejectedAccessToken]을 401로 거절했을 때 호출, 새 액세스 토큰을 돌려주고 갱신하지 못하면 null
     * 연결이 끊겨 갱신하지 못한 것은 예외를 그대로 던져 연결 실패로 전달
     */
    public suspend fun refreshAccessToken(rejectedAccessToken: String?): String?
}
