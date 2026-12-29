package com.itdam.app.core.di

import com.itdam.app.core.auth.KeystoreSecureStorage
import com.itdam.app.core.auth.SecureStorage
import org.koin.core.module.Module
import org.koin.dsl.module

private const val DRAFT_STORAGE_NAME = "itdam_input_drafts"

/** Context는 앱이 [initKoin]에서 androidContext로 등록 */
internal actual fun platformModule(): Module =
    module {
        single<SecureStorage> { KeystoreSecureStorage(context = get()) }
        single<SecureStorage>(DraftStorage) { KeystoreSecureStorage(context = get(), name = DRAFT_STORAGE_NAME) }
    }
