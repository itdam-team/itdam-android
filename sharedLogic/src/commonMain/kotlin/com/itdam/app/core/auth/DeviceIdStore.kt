package com.itdam.app.core.auth

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** 서버가 기기마다 로그인을 하나씩 두는 데 쓰는 기기 식별값, 처음 한 번 만들고 로그아웃 · 탈퇴 뒤에도 유지 */
internal class DeviceIdStore(
    private val storage: SecureStorage,
) {
    private val mutex = Mutex()
    private var cached: String? = null

    /** 보관한 식별값, 없으면 새로 만들어 보관 */
    suspend fun getOrCreate(): String =
        mutex.withLock {
            cached ?: (storage.read(DEVICE_ID_KEY) ?: create()).also { cached = it }
        }

    @OptIn(ExperimentalUuidApi::class)
    private suspend fun create(): String = Uuid.random().toString().also { storage.write(DEVICE_ID_KEY, it) }

    private companion object {
        const val DEVICE_ID_KEY = "device_id"
    }
}
