package com.itdam.app.data.remote

import com.itdam.app.core.auth.AuthTokens
import com.itdam.app.domain.model.SignupStage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 소셜 로그인 요청 */
@Serializable
internal data class LoginRequest(
    @SerialName("provider_token") val providerToken: String,
    @SerialName("device_id") val deviceId: String,
)

/** 토큰 갱신 요청 */
@Serializable
internal data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

/** 로그아웃 요청, 액세스 토큰이 만료됐어도 리프레시 토큰으로 처리됨 */
@Serializable
internal data class LogoutRequest(
    @SerialName("device_id") val deviceId: String,
    @SerialName("refresh_token") val refreshToken: String,
)

/** 로그인과 토큰 갱신의 응답 가운데 앱이 쓰는 값 */
@Serializable
internal data class AuthTokensResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("signup_step") val signupStep: SignupStepDto,
) {
    fun toAuthTokens(): AuthTokens = AuthTokens(accessToken = accessToken, refreshToken = refreshToken)
}

/** 내 정보의 응답 가운데 가입 단계 */
@Serializable
internal data class MeResponse(
    @SerialName("signup_step") val signupStep: SignupStepDto,
)

/** 서버의 가입 단계 */
@Serializable
internal enum class SignupStepDto {
    CONSENT,
    PROFILE,
    DONE,
    ;

    fun toSignupStage(): SignupStage =
        when (this) {
            CONSENT -> SignupStage.CONSENT_PENDING
            PROFILE -> SignupStage.BASIC_INFO_PENDING
            DONE -> SignupStage.COMPLETED
        }
}
