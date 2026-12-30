package com.itdam.app.platform

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.NoCredentialException
import com.kakao.sdk.common.model.AuthError
import com.kakao.sdk.common.model.AuthErrorCause
import com.kakao.sdk.common.model.AuthErrorResponse
import com.kakao.sdk.common.model.ClientError
import com.kakao.sdk.common.model.ClientErrorCause
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

class SocialTokenResultTest {
    @Test
    fun kakaoToken_isPassedOn() {
        assertEquals(SocialTokenResult.Success(TOKEN), toSocialTokenResult(accessToken = TOKEN, error = null))
    }

    @Test
    fun kakaoWindowClosedOrConsentDenied_isCancelled() {
        val closed = ClientError(ClientErrorCause.Cancelled)
        val denied = authError(AuthErrorCause.AccessDenied)

        assertEquals(SocialTokenResult.Cancelled, toSocialTokenResult(accessToken = null, error = closed))
        assertEquals(SocialTokenResult.Cancelled, toSocialTokenResult(accessToken = null, error = denied))
    }

    @Test
    fun kakaoLostConnection_isNetworkError() {
        assertEquals(SocialTokenResult.NetworkError, toSocialTokenResult(accessToken = null, error = IOException()))
    }

    @Test
    fun otherKakaoErrors_areFailed() {
        val errors =
            listOf(
                ClientError(ClientErrorCause.NotSupported),
                authError(AuthErrorCause.Misconfigured),
                authError(AuthErrorCause.ServerError),
                IllegalStateException(),
                // 토큰도 오류도 없이 끝난 경우
                null,
            )

        errors.forEach { error -> assertEquals(SocialTokenResult.Failed, toSocialTokenResult(accessToken = null, error = error)) }
    }

    @Test
    fun googleWindowClosed_isCancelledEvenWhenOffline() {
        val closed = GetCredentialCancellationException()

        assertEquals(SocialTokenResult.Cancelled, closed.toSocialTokenResult(isOnline = true))
        assertEquals(SocialTokenResult.Cancelled, closed.toSocialTokenResult(isOnline = false))
    }

    @Test
    fun otherGoogleErrors_areToldApartByConnection() {
        val errors = listOf(GetCredentialUnknownException(), GetCredentialInterruptedException(), NoCredentialException())

        errors.forEach { error ->
            assertEquals(SocialTokenResult.Failed, error.toSocialTokenResult(isOnline = true))
            assertEquals(SocialTokenResult.NetworkError, error.toSocialTokenResult(isOnline = false))
        }
    }

    private fun authError(cause: AuthErrorCause): AuthError =
        AuthError(statusCode = BAD_REQUEST, reason = cause, response = AuthErrorResponse(error = "", errorDescription = null))

    private companion object {
        const val TOKEN = "social-token"
        const val BAD_REQUEST = 400
    }
}
