package com.itdam.app.platform

import android.content.Context
import com.kakao.sdk.auth.model.OAuthToken
import com.kakao.sdk.common.model.AuthError
import com.kakao.sdk.common.model.AuthErrorCause
import com.kakao.sdk.common.model.ClientError
import com.kakao.sdk.common.model.ClientErrorCause
import com.kakao.sdk.user.UserApiClient
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import kotlin.coroutines.resume

/** 카카오톡이나 브라우저로 인증해 액세스 토큰을 받음, [isKakaoReady]가 false면 앱 키가 없는 것이라 항상 실패 */
internal class KakaoTokenClient(
    private val isKakaoReady: Boolean,
    private val activityHolder: CurrentActivityHolder,
) {
    /** 카카오톡이 있으면 카카오톡으로 인증하고, 없거나 카카오톡에서 실패하면 브라우저의 카카오 계정으로 인증 */
    suspend fun requestToken(): SocialTokenResult {
        val activity = activityHolder.current
        if (!isKakaoReady || activity == null) return SocialTokenResult.Failed
        if (UserApiClient.instance.isKakaoTalkLoginAvailable(activity)) {
            val talkResult = loginWithKakaoTalk(activity)
            // 직접 취소했거나 연결이 끊겼으면 브라우저를 이어서 열지 않음
            if (talkResult != SocialTokenResult.Failed) return talkResult
        }
        return loginWithKakaoAccount(activity)
    }

    /** 카카오에서 로그아웃하고 SDK가 메모리에 보관한 토큰을 삭제, 카카오에 알리지 못해도 메모리에서는 삭제됨 */
    fun discardToken() {
        if (isKakaoReady) UserApiClient.instance.logout {}
    }

    private suspend fun loginWithKakaoTalk(context: Context): SocialTokenResult =
        awaitToken { callback -> UserApiClient.instance.loginWithKakaoTalk(context, callback = callback) }

    private suspend fun loginWithKakaoAccount(context: Context): SocialTokenResult =
        awaitToken { callback -> UserApiClient.instance.loginWithKakaoAccount(context, callback = callback) }

    private suspend fun awaitToken(login: (callback: (OAuthToken?, Throwable?) -> Unit) -> Unit): SocialTokenResult =
        suspendCancellableCoroutine { continuation ->
            login { token, error ->
                if (continuation.isActive) {
                    continuation.resume(toSocialTokenResult(token?.accessToken, error))
                } else if (token != null) {
                    // 기다리는 동안 화면을 떠나 쓰지 않을 토큰은 바로 삭제
                    discardToken()
                }
            }
        }
}

/** 카카오 인증 결과를 받은 토큰이나 취소 · 연결 끊김 · 실패로 나눔 */
internal fun toSocialTokenResult(
    accessToken: String?,
    error: Throwable?,
): SocialTokenResult =
    when {
        error == null && accessToken != null -> SocialTokenResult.Success(accessToken)

        // 인증 창을 닫음
        error is ClientError && error.reason == ClientErrorCause.Cancelled -> SocialTokenResult.Cancelled

        // 동의 화면에서 취소
        error is AuthError && error.reason == AuthErrorCause.AccessDenied -> SocialTokenResult.Cancelled

        error is IOException -> SocialTokenResult.NetworkError

        else -> SocialTokenResult.Failed
    }
