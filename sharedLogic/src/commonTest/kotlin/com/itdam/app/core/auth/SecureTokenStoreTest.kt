package com.itdam.app.core.auth

import com.itdam.app.core.network.AppJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SecureTokenStoreTest {
    private val storage = InMemorySecureStorage()
    private val tokens = AuthTokens(accessToken = "access-1", refreshToken = "refresh-1")
    private val otherTokens = AuthTokens(accessToken = "access-2", refreshToken = "refresh-2")

    /** 앱을 다시 연 것처럼 메모리에 남은 값이 없는 보관소 */
    private fun reopenedStore() = SecureTokenStore(storage, AppJson)

    @Test
    fun savedTokens_remainAfterReopening() =
        runTest {
            reopenedStore().save(tokens)

            assertEquals(tokens, reopenedStore().load())
        }

    @Test
    fun clearedTokens_doNotComeBackAfterReopening() =
        runTest {
            val store = reopenedStore()
            store.save(tokens)

            store.clear()

            assertNull(store.load())
            assertNull(reopenedStore().load())
        }

    @Test
    fun replace_onlyWhenStoredTokensAreExpected() =
        runTest {
            val store = reopenedStore()
            store.save(tokens)

            assertFalse(store.replace(expected = otherTokens, updated = null))
            assertEquals(tokens, store.load())

            assertTrue(store.replace(expected = tokens, updated = otherTokens))
            assertEquals(otherTokens, reopenedStore().load())
        }

    @Test
    fun unreadableValue_isTreatedAsLoggedOut() =
        runTest {
            storage.write(SecureTokenStore.TOKENS_KEY, "알 수 없는 값")

            assertNull(reopenedStore().load())
        }

    @Test
    fun tokensText_doesNotRevealValues() {
        assertFalse("access-1" in tokens.toString())
        assertFalse("refresh-1" in tokens.toString())
    }

    @Test
    fun deviceId_isCreatedOnceAndKept() =
        runTest {
            val deviceId = DeviceIdStore(storage).getOrCreate()

            assertEquals(deviceId, DeviceIdStore(storage).getOrCreate())
            assertNotEquals(deviceId, DeviceIdStore(InMemorySecureStorage()).getOrCreate())
        }
}
