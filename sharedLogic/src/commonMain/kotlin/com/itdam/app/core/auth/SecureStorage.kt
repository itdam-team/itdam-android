package com.itdam.app.core.auth

/** 값을 암호화해 기기에 보관하는 플랫폼별 저장소, Android는 Keystore로 암호화한 SharedPreferences, iOS는 Keychain */
internal interface SecureStorage {
    /** 보관한 값, 없거나 복호화할 수 없으면 null */
    suspend fun read(key: String): String?

    /** 기기 문제로 보관하지 못해도 예외를 던지지 않음, 다음에 읽으면 없는 값으로 봄 */
    suspend fun write(
        key: String,
        value: String,
    )

    suspend fun remove(key: String)
}
