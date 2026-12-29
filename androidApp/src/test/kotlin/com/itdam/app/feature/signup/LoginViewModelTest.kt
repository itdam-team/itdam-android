package com.itdam.app.feature.signup

import androidx.lifecycle.viewModelScope
import com.itdam.app.core.error.ApiError
import com.itdam.app.core.result.ApiResult
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeAuthRepository
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.feature.MemoryInputDraftRepository
import com.itdam.app.platform.SocialTokenProvider
import com.itdam.app.platform.SocialTokenResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val authRepository = RecordingAuthRepository()

    // 계정 인증의 결과, 테스트마다 바꿈
    private var socialResult: suspend () -> SocialTokenResult = { SocialTokenResult.Success(TOKEN) }

    // 앱에 남은 토큰을 지운 계정
    private val discardedProviders = mutableListOf<LoginProvider>()
    private val viewModel =
        LoginViewModel(
            authRepository = authRepository,
            socialTokenProvider =
                object : SocialTokenProvider {
                    override suspend fun requestToken(provider: LoginProvider): SocialTokenResult = socialResult()

                    override fun discardToken(provider: LoginProvider) {
                        discardedProviders += provider
                    }
                },
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.collectEvents(): List<LoginEvent> {
        val events = mutableListOf<LoginEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        return events
    }

    @Test
    fun authenticated_logsInWithReceivedToken() =
        runTest {
            val events = collectEvents()

            viewModel.login(LoginProvider.KAKAO)

            assertEquals(listOf(LoginProvider.KAKAO to TOKEN), authRepository.logins)
            assertEquals(listOf<LoginEvent>(LoginEvent.LoggedIn(SignupStage.CONSENT_PENDING)), events)
        }

    @Test
    fun loggedIn_blocksLoginUntilMovedToNextScreen() =
        runTest {
            viewModel.login(LoginProvider.KAKAO)
            assertTrue(viewModel.uiState.value.isLoggingIn)
            viewModel.login(LoginProvider.GOOGLE)
            assertEquals(listOf(LoginProvider.KAKAO to TOKEN), authRepository.logins)

            // 다음 화면으로 이동한 뒤, 뒤로 돌아와 다시 로그인
            viewModel.finishLogin()
            assertFalse(viewModel.uiState.value.isLoggingIn)
            viewModel.login(LoginProvider.GOOGLE)
            assertEquals(listOf(LoginProvider.KAKAO to TOKEN, LoginProvider.GOOGLE to TOKEN), authRepository.logins)
        }

    @Test
    fun cancelledAuthentication_staysWithoutToast() =
        runTest {
            val events = collectEvents()
            socialResult = { SocialTokenResult.Cancelled }

            viewModel.login(LoginProvider.GOOGLE)

            assertTrue(events.isEmpty())
            assertTrue(authRepository.logins.isEmpty())
            assertFalse(viewModel.uiState.value.isLoggingIn)
        }

    @Test
    fun failedAuthentication_showsFailureWithoutLoggingIn() =
        runTest {
            val events = collectEvents()
            socialResult = { SocialTokenResult.Failed }

            viewModel.login(LoginProvider.GOOGLE)

            assertEquals(listOf<LoginEvent>(LoginEvent.LoginFailed), events)
            assertTrue(authRepository.logins.isEmpty())
            assertFalse(viewModel.uiState.value.isLoggingIn)
        }

    @Test
    fun lostConnectionWhileAuthenticating_showsNoConnection() =
        runTest {
            val events = collectEvents()
            socialResult = { SocialTokenResult.NetworkError }

            viewModel.login(LoginProvider.KAKAO)

            assertEquals(listOf<LoginEvent>(LoginEvent.NoConnection), events)
            assertTrue(authRepository.logins.isEmpty())
            assertFalse(viewModel.uiState.value.isLoggingIn)
        }

    @Test
    fun serverLoginFinished_discardsTokenWhetherItSucceededOrNot() =
        runTest {
            viewModel.login(LoginProvider.KAKAO)
            assertEquals(listOf(LoginProvider.KAKAO), discardedProviders)
            viewModel.finishLogin()

            authRepository.failure = ApiResult.NetworkError(IllegalStateException())
            viewModel.login(LoginProvider.KAKAO)
            assertEquals(listOf(LoginProvider.KAKAO, LoginProvider.KAKAO), discardedProviders)
        }

    @Test
    fun leavingWhileLoggingInToServer_discardsToken() =
        runTest {
            authRepository.beforeResult = { awaitCancellation() }
            viewModel.login(LoginProvider.KAKAO)
            assertTrue(discardedProviders.isEmpty())

            viewModel.viewModelScope.cancel()

            assertEquals(listOf(LoginProvider.KAKAO), discardedProviders)
        }

    @Test
    fun serverFailure_isToldApartFromLostConnection() =
        runTest {
            val events = collectEvents()

            authRepository.failure = ApiResult.ServerError(ApiError("SOCIAL_TOKEN_INVALID", ""), httpStatus = 401)
            viewModel.login(LoginProvider.KAKAO)
            authRepository.failure = ApiResult.NetworkError(IllegalStateException())
            viewModel.login(LoginProvider.KAKAO)

            assertEquals(listOf(LoginEvent.LoginFailed, LoginEvent.NoConnection), events)
            assertFalse(viewModel.uiState.value.isLoggingIn)
        }

    @Test
    fun tapWhileAuthenticating_isIgnored() =
        runTest {
            val authentication = CompletableDeferred<SocialTokenResult>()
            socialResult = { authentication.await() }

            viewModel.login(LoginProvider.KAKAO)
            assertTrue(viewModel.uiState.value.isLoggingIn)
            viewModel.login(LoginProvider.GOOGLE)
            authentication.complete(SocialTokenResult.Success(TOKEN))

            assertEquals(listOf(LoginProvider.KAKAO to TOKEN), authRepository.logins)
        }

    /** 로그인에 넘어온 값을 기록하고, [failure]가 있으면 [beforeResult]를 마친 뒤 그 결과를 돌려주는 저장소 */
    private class RecordingAuthRepository(
        private val delegate: AuthRepository = FakeAuthRepository(FakeAccount(), MemoryInputDraftRepository()),
    ) : AuthRepository by delegate {
        val logins = mutableListOf<Pair<LoginProvider, String>>()
        var failure: ApiResult<Nothing>? = null
        var beforeResult: suspend () -> Unit = {}

        override suspend fun login(
            provider: LoginProvider,
            providerToken: String,
        ): ApiResult<SignupStage> {
            logins += provider to providerToken
            beforeResult()
            return failure ?: delegate.login(provider, providerToken)
        }
    }

    private companion object {
        const val TOKEN = "social-token"
    }
}
