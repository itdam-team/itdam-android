package com.itdam.app.core.auth

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * [SecureStorage]에 토큰을 보관
 * 두 토큰을 값 하나로 묶어 저장해 한쪽만 바뀐 채 남지 않게 하고, 요청마다 복호화하지 않도록 읽은 값을 메모리에 둠
 */
internal class SecureTokenStore(
    private val storage: SecureStorage,
    private val json: Json,
) : TokenStore {
    private val mutex = Mutex()
    private var cached: AuthTokens? = null
    private var isLoaded = false

    override suspend fun load(): AuthTokens? = mutex.withLock { current() }

    override suspend fun save(tokens: AuthTokens) = mutex.withLock { store(tokens) }

    override suspend fun replace(
        expected: AuthTokens,
        updated: AuthTokens?,
    ): Boolean =
        mutex.withLock {
            if (current() != expected) return@withLock false
            store(updated)
            true
        }

    override suspend fun clear() = mutex.withLock { store(null) }

    private suspend fun current(): AuthTokens? {
        if (!isLoaded) {
            cached = storage.read(TOKENS_KEY)?.let(::decode)
            isLoaded = true
        }
        return cached
    }

    // 기기에 쓰지 못해도 앱을 켜 둔 동안은 새 토큰을 쓰도록 메모리부터 바꿈
    private suspend fun store(tokens: AuthTokens?) {
        cached = tokens
        isLoaded = true
        if (tokens == null) {
            storage.remove(TOKENS_KEY)
        } else {
            storage.write(TOKENS_KEY, json.encodeToString(tokens))
        }
    }

    private fun decode(value: String): AuthTokens? =
        try {
            json.decodeFromString<AuthTokens>(value)
        } catch (e: SerializationException) {
            null
        }

    internal companion object {
        const val TOKENS_KEY = "auth_tokens"
    }
}
