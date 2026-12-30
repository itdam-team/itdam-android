package com.itdam.app.core.auth

import com.itdam.app.core.network.AppJson
import kotlinx.coroutines.test.runTest
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TokenAccountIdProviderTest {
    private val tokenStore = SecureTokenStore(InMemorySecureStorage(), AppJson)
    private val provider = TokenAccountIdProvider(tokenStore, AppJson)

    private suspend fun accountIdOf(accessToken: String): String? {
        tokenStore.save(AuthTokens(accessToken = accessToken, refreshToken = "refresh"))
        return provider.accountId()
    }

    private fun jwt(payload: String): String {
        val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
        return listOf("{}", payload).joinToString(".") { base64.encode(it.encodeToByteArray()) } + ".signature"
    }

    @Test
    fun accountId_isSubjectOfToken() =
        runTest {
            assertEquals("42", accountIdOf(jwt("""{"sub":"42","sid":7,"exp":1}""")))
            assertEquals("42", accountIdOf(jwt("""{"sub":42}""")))
        }

    @Test
    fun loggedOutOrUnreadableToken_hasNoAccount() =
        runTest {
            assertNull(provider.accountId())
            assertNull(accountIdOf("not-a-jwt"))
            assertNull(accountIdOf("a.%%%.b"))
            assertNull(accountIdOf(jwt("""{"sid":7}""")))
            assertNull(accountIdOf(jwt("[]")))
        }
}
