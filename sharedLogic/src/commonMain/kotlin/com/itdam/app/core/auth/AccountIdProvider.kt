package com.itdam.app.core.auth

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64

/** 기기에 둔 내용이 지금 로그인한 계정의 것인지 가르는 데 쓰는 계정 번호 */
internal fun interface AccountIdProvider {
    /** 로그인 전이면 null */
    suspend fun accountId(): String?
}

/** 액세스 토큰(JWT)에 담긴 사용자 번호를 읽음, 서명은 서버가 확인하므로 여기서는 가르는 데만 씀 */
internal class TokenAccountIdProvider(
    private val tokenStore: TokenStore,
    private val json: Json,
) : AccountIdProvider {
    override suspend fun accountId(): String? {
        val payload =
            tokenStore
                .load()
                ?.accessToken
                ?.split(JWT_SEPARATOR)
                ?.getOrNull(JWT_PAYLOAD_INDEX) ?: return null
        return try {
            val claims = json.parseToJsonElement(jwtBase64.decode(payload).decodeToString()).jsonObject
            claims[USER_ID_CLAIM]?.jsonPrimitive?.content
        } catch (e: SerializationException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    private companion object {
        const val JWT_SEPARATOR = '.'
        const val JWT_PAYLOAD_INDEX = 1
        const val USER_ID_CLAIM = "sub"
        val jwtBase64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)
    }
}
