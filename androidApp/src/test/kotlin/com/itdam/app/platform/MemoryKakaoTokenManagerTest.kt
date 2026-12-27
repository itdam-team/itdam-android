package com.itdam.app.platform

import com.kakao.sdk.auth.model.OAuthToken
import java.util.Date
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MemoryKakaoTokenManagerTest {
    private val tokenManager = MemoryKakaoTokenManager()

    @Test
    fun receivedToken_isKeptUntilCleared() {
        assertNull(tokenManager.getToken())

        tokenManager.setToken(TOKEN)
        assertEquals(TOKEN, tokenManager.getToken())

        tokenManager.clear()
        assertNull(tokenManager.getToken())
    }

    @Test
    fun restartedApp_hasNoToken() {
        tokenManager.setToken(TOKEN)

        assertNull(MemoryKakaoTokenManager().getToken())
    }

    private companion object {
        val TOKEN =
            OAuthToken(
                accessToken = "access",
                accessTokenExpiresAt = Date(0),
                refreshToken = "refresh",
                refreshTokenExpiresAt = Date(0),
            )
    }
}
