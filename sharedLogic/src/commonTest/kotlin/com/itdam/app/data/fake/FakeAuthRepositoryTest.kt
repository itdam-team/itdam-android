package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.data.local.testInputDraftRepository
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.SignupStage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeAuthRepositoryTest {
    private val account = FakeAccount()
    private val auth = FakeAuthRepository(account, testInputDraftRepository())

    @Test
    fun appleLogin_returnsSignupStage() =
        runTest {
            assertEquals(ApiResult.Success(SignupStage.NOT_LOGGED_IN), auth.currentStage())

            assertEquals(ApiResult.Success(SignupStage.CONSENT_PENDING), auth.login(LoginProvider.APPLE, "social-token"))
            assertEquals(ApiResult.Success(SignupStage.CONSENT_PENDING), auth.currentStage())
        }

    @Test
    fun everyProvider_logsInToSameAccount() =
        runTest {
            account.changeStage(SignupStage.BASIC_INFO_PENDING)

            LoginProvider.entries.forEach { provider ->
                auth.logout()
                assertEquals(ApiResult.Success(SignupStage.NOT_LOGGED_IN), auth.currentStage())

                assertEquals(ApiResult.Success(SignupStage.BASIC_INFO_PENDING), auth.login(provider, "social-token"), "$provider")
            }
        }

    @Test
    fun storedLogin_alwaysExists() =
        runTest {
            assertTrue(auth.hasStoredLogin())

            auth.login(LoginProvider.KAKAO, "social-token")
            auth.logout()
            assertTrue(auth.hasStoredLogin())
        }
}
