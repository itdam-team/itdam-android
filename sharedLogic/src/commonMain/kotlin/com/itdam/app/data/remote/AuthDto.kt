package com.itdam.app.data.remote

import com.itdam.app.core.auth.AuthTokens
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 토큰 갱신 요청 */
@Serializable
internal data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

/** 로그인과 토큰 갱신의 응답 가운데 앱이 쓰는 값 */
@Serializable
internal data class AuthTokensResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
) {
    fun toAuthTokens(): AuthTokens = AuthTokens(accessToken = accessToken, refreshToken = refreshToken)
}
