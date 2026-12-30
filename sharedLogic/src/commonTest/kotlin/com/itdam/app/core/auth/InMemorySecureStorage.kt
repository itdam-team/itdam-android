package com.itdam.app.core.auth

/** 기기의 암호화 저장소 대신 메모리에 두는 테스트용 저장소 */
internal class InMemorySecureStorage : SecureStorage {
    val values = mutableMapOf<String, String>()

    override suspend fun read(key: String): String? = values[key]

    override suspend fun write(
        key: String,
        value: String,
    ) {
        values[key] = value
    }

    override suspend fun remove(key: String) {
        values.remove(key)
    }
}
