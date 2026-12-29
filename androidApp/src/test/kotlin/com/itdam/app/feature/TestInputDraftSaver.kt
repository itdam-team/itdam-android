package com.itdam.app.feature

import com.itdam.app.domain.repository.InputDraftRepository
import com.itdam.app.feature.draft.InputDraftSaver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** 적는 즉시 [repository]에 남기는 테스트용 저장 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun testInputDraftSaver(repository: InputDraftRepository = MemoryInputDraftRepository()): InputDraftSaver =
    InputDraftSaver(repository, CoroutineScope(UnconfinedTestDispatcher()))
