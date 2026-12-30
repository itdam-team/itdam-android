package com.itdam.app.data.local

import com.itdam.app.core.auth.InMemorySecureStorage
import com.itdam.app.core.network.AppJson
import com.itdam.app.domain.repository.InputDraftRepository

/** 메모리에 두는 테스트용 적던 내용 저장소, 늘 같은 계정으로 로그인한 것으로 봄 */
internal fun testInputDraftRepository(): InputDraftRepository =
    SecureInputDraftRepository(storage = InMemorySecureStorage(), accountIdProvider = { "1" }, json = AppJson)
