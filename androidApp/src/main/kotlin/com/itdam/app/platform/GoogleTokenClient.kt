package com.itdam.app.platform

import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/** Google 계정을 고르는 창을 열어 ID 토큰을 받음, [webClientId]가 비어 있으면 항상 실패 */
internal class GoogleTokenClient(
    private val webClientId: String,
    private val activityHolder: CurrentActivityHolder,
    private val networkStatus: NetworkStatus,
) {
    suspend fun requestToken(): SocialTokenResult {
        val activity = activityHolder.current
        if (webClientId.isEmpty() || activity == null) return SocialTokenResult.Failed
        // 로그인 버튼용 창, 휴대폰에 Google 계정이 없으면 그 자리에서 추가할 수 있음
        val option = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            CredentialManager
                .create(activity)
                .getCredential(context = activity, request = request)
                .credential
                .toSocialTokenResult()
        } catch (exception: GetCredentialException) {
            exception.toSocialTokenResult(isOnline = networkStatus.isOnline())
        }
    }

    private fun Credential.toSocialTokenResult(): SocialTokenResult {
        if (this !is CustomCredential || type !in GOOGLE_ID_TOKEN_TYPES) return SocialTokenResult.Failed
        return try {
            SocialTokenResult.Success(GoogleIdTokenCredential.createFrom(data).idToken)
        } catch (_: GoogleIdTokenParsingException) {
            SocialTokenResult.Failed
        }
    }

    private companion object {
        val GOOGLE_ID_TOKEN_TYPES =
            setOf(
                GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
                GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL,
            )
    }
}

/** Google 인증 오류를 취소 · 연결 끊김 · 실패로 나눔, 오류에 연결 끊김이 따로 없어 [isOnline]으로 구분 */
internal fun GetCredentialException.toSocialTokenResult(isOnline: Boolean): SocialTokenResult =
    when {
        this is GetCredentialCancellationException -> SocialTokenResult.Cancelled
        !isOnline -> SocialTokenResult.NetworkError
        else -> SocialTokenResult.Failed
    }
