package com.itdam.app.platform

import com.itdam.app.domain.model.LoginProvider

/** 카카오 · Google 인증을 거쳐 서버 로그인에 넘길 토큰을 받음 */
internal interface SocialTokenProvider {
    suspend fun requestToken(provider: LoginProvider): SocialTokenResult

    /** 서버 로그인에 쓰고 나서 앱에 남은 [provider]의 토큰을 삭제 */
    fun discardToken(provider: LoginProvider)
}

/** 카카오 · Google 인증 결과 */
internal sealed interface SocialTokenResult {
    /** 인증을 마침, Google은 ID 토큰이고 카카오는 액세스 토큰 */
    data class Success(
        val token: String,
    ) : SocialTokenResult {
        /** 토큰 값이 로그나 오류 메시지에 남지 않도록 가림 */
        override fun toString(): String = "Success(***)"
    }

    /** 인증 창을 닫거나 취소함 */
    data object Cancelled : SocialTokenResult

    /** 인증하는 동안 인터넷에 연결되지 않음 */
    data object NetworkError : SocialTokenResult

    data object Failed : SocialTokenResult
}

/** mock 저장소를 쓸 때 인증 창 없이 바로 성공, 가짜 로그인은 토큰 값을 보지 않음 */
internal class FakeSocialTokenProvider : SocialTokenProvider {
    override suspend fun requestToken(provider: LoginProvider): SocialTokenResult = SocialTokenResult.Success(FAKE_TOKEN)

    override fun discardToken(provider: LoginProvider) = Unit

    private companion object {
        const val FAKE_TOKEN = "fake-social-token"
    }
}

/** 서버 저장소를 쓸 때 사용, 고른 계정의 인증 창을 열어 토큰을 받음 */
internal class SdkSocialTokenProvider(
    private val googleTokenClient: GoogleTokenClient,
    private val kakaoTokenClient: KakaoTokenClient,
) : SocialTokenProvider {
    override suspend fun requestToken(provider: LoginProvider): SocialTokenResult =
        when (provider) {
            LoginProvider.GOOGLE -> googleTokenClient.requestToken()

            LoginProvider.KAKAO -> kakaoTokenClient.requestToken()

            // 안드로이드 화면에는 Apple 버튼이 없음
            LoginProvider.APPLE -> SocialTokenResult.Failed
        }

    override fun discardToken(provider: LoginProvider) {
        // 받은 토큰을 따로 보관하는 것은 카카오 SDK뿐
        if (provider == LoginProvider.KAKAO) kakaoTokenClient.discardToken()
    }
}
