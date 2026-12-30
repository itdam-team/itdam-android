package com.itdam.app.data.remote

import com.itdam.app.core.auth.DeviceIdStore
import com.itdam.app.core.auth.TokenStore
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.InputDraftRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody

/**
 * 서버 로그인과 가입 단계, 로그아웃과 탈퇴
 *
 * @param client 액세스 토큰을 붙이고 만료되면 갱신하는 HttpClient
 * @param unauthenticatedClient 인증 헤더가 없는 HttpClient, 로그인 전용
 */
internal class RemoteAuthRepository(
    private val client: HttpClient,
    private val unauthenticatedClient: HttpClient,
    private val tokenStore: TokenStore,
    private val deviceIdStore: DeviceIdStore,
    private val inputDraftRepository: InputDraftRepository,
) : AuthRepository {
    /** 보관한 토큰이 없으면 서버에 묻지 않고 로그인 전, 조회하는 사이 로그인이 풀려도 실패가 아닌 로그인 전으로 전달 */
    override suspend fun currentStage(): ApiResult<SignupStage> {
        if (tokenStore.load() == null) return notLoggedIn
        val result = safeApiCall<MeResponse> { client.get(ME_PATH) }.map { it.signupStep.toSignupStage() }
        return if (result is ApiResult.ServerError && tokenStore.load() == null) notLoggedIn else result
    }

    override suspend fun hasStoredLogin(): Boolean = tokenStore.load() != null

    override suspend fun login(
        provider: LoginProvider,
        providerToken: String,
    ): ApiResult<SignupStage> =
        safeApiCall<AuthTokensResponse> {
            val request = LoginRequest(providerToken = providerToken, deviceId = deviceIdStore.getOrCreate())
            unauthenticatedClient.post("auth/${provider.path}/login") { setBody(request) }
        }.map { response ->
            tokenStore.save(response.toAuthTokens())
            response.signupStep.toSignupStage()
        }

    /** 서버가 처리한 뒤에만 토큰을 지움, 실패하면 로그인한 채로 남음 */
    override suspend fun logout(): ApiResult<Unit> {
        val tokens = tokenStore.load() ?: return ApiResult.Success(Unit)
        return safeApiCall<Unit> {
            val request = LogoutRequest(deviceId = deviceIdStore.getOrCreate(), refreshToken = tokens.refreshToken)
            client.post(LOGOUT_PATH) { setBody(request) }
        }.map { clearDevice() }
    }

    override suspend fun withdraw(): ApiResult<Unit> = safeApiCall<Unit> { client.delete(ME_PATH) }.map { clearDevice() }

    /** 기기에 남은 로그인과 적던 내용을 지움, 로그인이 풀린 것과 달리 사용자가 직접 나간 때만 */
    private suspend fun clearDevice() {
        tokenStore.clear()
        inputDraftRepository.deleteAll()
    }

    /** 로그인 주소에 넣는 이름, 배포 서버는 아직 Apple을 받지 않아 오류로 응답 */
    private val LoginProvider.path: String
        get() =
            when (this) {
                LoginProvider.GOOGLE -> "google"
                LoginProvider.KAKAO -> "kakao"
                LoginProvider.APPLE -> "apple"
            }

    private companion object {
        const val ME_PATH = "me"
        const val LOGOUT_PATH = "auth/logout"
        val notLoggedIn = ApiResult.Success(SignupStage.NOT_LOGGED_IN)
    }
}
