package com.itdam.app.core.auth

/** 로그인 토큰 보관소, 앱을 다시 열어도 로그인이 유지되도록 기기에 암호화해 보관 */
public interface TokenStore {
    /** 보관한 토큰, 로그인 전이거나 읽을 수 없으면 null */
    public suspend fun load(): AuthTokens?

    /** 로그인에 성공했을 때 보관, 앞의 토큰은 덮어씀 */
    public suspend fun save(tokens: AuthTokens)

    /**
     * 보관한 토큰이 아직 [expected]일 때만 [updated]로 바꾸고 바꿨는지 돌려줌, [updated]가 null이면 지움
     * 갱신하는 사이 로그아웃했거나 다시 로그인했으면 그 결과를 덮지 않게 함
     */
    public suspend fun replace(
        expected: AuthTokens,
        updated: AuthTokens?,
    ): Boolean

    /** 로그아웃 · 탈퇴 뒤 삭제 */
    public suspend fun clear()
}
