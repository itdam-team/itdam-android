package com.itdam.app.core.auth

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Android Keystore의 키로 암호화해 앱 전용 SharedPreferences에 보관
 * 키는 기기 밖으로 나가지 않고, 키를 쓸 수 없게 되면 값을 지워 로그인 전으로 봄
 *
 * @param name 파일과 키의 이름, 한쪽 키가 망가져도 다른 쪽 값이 남도록 쓰임마다 다르게 둠
 */
internal class KeystoreSecureStorage(
    context: Context,
    private val name: String = DEFAULT_NAME,
) : SecureStorage {
    // 파일을 읽는 일이라 처음 쓸 때 IO 스레드에서 엶
    private val preferences: SharedPreferences by lazy { context.getSharedPreferences(name, Context.MODE_PRIVATE) }

    private val keyAlias = name + KEY_ALIAS_SUFFIX

    override suspend fun read(key: String): String? =
        withContext(Dispatchers.IO) {
            val stored = preferences.getString(key, null) ?: return@withContext null
            try {
                decrypt(stored)
            } catch (e: GeneralSecurityException) {
                discard(key)
            } catch (e: ProviderException) {
                discard(key)
            } catch (e: IllegalArgumentException) {
                discard(key)
            }
        }

    override suspend fun write(
        key: String,
        value: String,
    ) {
        withContext(Dispatchers.IO) {
            // 망가진 키 때문에 계속 보관하지 못하는 일이 없도록 키를 새로 만들어 한 번 더 시도
            val encrypted = encryptOrNull(value) ?: deleteKey().let { encryptOrNull(value) }
            // null이면 앞의 값도 지움
            preferences.edit().putString(key, encrypted).commit()
        }
    }

    override suspend fun remove(key: String) {
        withContext(Dispatchers.IO) { preferences.edit().remove(key).commit() }
    }

    private fun discard(key: String): String? {
        preferences.edit().remove(key).commit()
        return null
    }

    private fun encryptOrNull(value: String): String? =
        try {
            encrypt(value)
        } catch (e: GeneralSecurityException) {
            null
        } catch (e: ProviderException) {
            null
        }

    private fun deleteKey() {
        try {
            openKeyStore().deleteEntry(keyAlias)
        } catch (e: GeneralSecurityException) {
            // 지우지 못하면 다시 시도한 암호화도 실패해 값을 보관하지 않음
        }
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        return Base64.getEncoder().encodeToString(cipher.iv + cipher.doFinal(value.encodeToByteArray()))
    }

    private fun decrypt(stored: String): String {
        val bytes = Base64.getDecoder().decode(stored)
        val parameters = GCMParameterSpec(TAG_LENGTH_BITS, bytes, 0, IV_LENGTH_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.DECRYPT_MODE, secretKey(), parameters) }
        return cipher.doFinal(bytes, IV_LENGTH_BYTES, bytes.size - IV_LENGTH_BYTES).decodeToString()
    }

    // 값마다 동시에 불려도 키를 두 번 만들지 않게 함
    @Synchronized
    private fun secretKey(): SecretKey = openKeyStore().getKey(keyAlias, null) as? SecretKey ?: createKey()

    private fun openKeyStore(): KeyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }

    private fun createKey(): SecretKey {
        val spec =
            KeyGenParameterSpec
                .Builder(keyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build()
        return KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            .apply { init(spec) }
            .generateKey()
    }

    private companion object {
        const val DEFAULT_NAME = "itdam_secure_storage"
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val KEY_ALIAS_SUFFIX = "_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_SIZE_BITS = 256
        const val TAG_LENGTH_BITS = 128
        const val IV_LENGTH_BYTES = 12
    }
}
