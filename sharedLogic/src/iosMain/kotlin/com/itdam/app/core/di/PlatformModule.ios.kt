package com.itdam.app.core.di

import com.itdam.app.core.auth.KeychainSecureStorage
import com.itdam.app.core.auth.SecureStorage
import com.itdam.app.core.auth.SecureTokenStore
import com.itdam.app.data.local.SecureInputDraftRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

private const val INSTALLED_KEY = "itdam_installed"

internal actual fun platformModule(): Module =
    module {
        single<SecureStorage> { KeychainSecureStorage().also(::removeValuesOfPreviousInstall) }
        // Keychain은 값마다 따로 암호화하므로 로그인 토큰과 같은 저장소 사용
        single<SecureStorage>(DraftStorage) { get<SecureStorage>() }
    }

/**
 * 앱을 지웠다가 다시 깔고 처음 열면 남아 있던 토큰과 적던 내용을 삭제
 * Keychain은 앱을 지워도 남지만 UserDefaults는 함께 지워지는 것으로 구분
 */
private fun removeValuesOfPreviousInstall(storage: KeychainSecureStorage) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (defaults.boolForKey(INSTALLED_KEY)) return
    storage.delete(SecureTokenStore.TOKENS_KEY)
    storage.delete(SecureInputDraftRepository.DRAFTS_KEY)
    defaults.setBool(true, forKey = INSTALLED_KEY)
}
