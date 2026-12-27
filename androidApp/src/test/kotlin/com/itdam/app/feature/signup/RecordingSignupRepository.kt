package com.itdam.app.feature.signup

import com.itdam.app.core.result.ApiResult
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.domain.model.ConsentDocument
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.ServiceConsent
import com.itdam.app.domain.repository.SignupRepository

/** 동의 문서와 동의 저장의 결과를 테스트마다 바꾸고, 저장할 때 넘어온 문서를 기록하는 저장소, 응답을 늦출 수 있음 */
internal class RecordingSignupRepository : SignupRepository by FakeSignupRepository(FakeAccount()) {
    var documents: ApiResult<List<ConsentDocument>> = ApiResult.Success(emptyList())
    var saveResult: ApiResult<ConsentSaveResult> = ApiResult.Success(ConsentSaveResult.SAVED)
    var documentRequestCount = 0
        private set

    /** 결과를 돌려주기 전에 기다리는 일 */
    var beforeResult: suspend () -> Unit = {}
    val savedDocuments = mutableListOf<List<ConsentDocument>>()

    override suspend fun getConsentDocuments(): ApiResult<List<ConsentDocument>> {
        documentRequestCount++
        beforeResult()
        return documents
    }

    override suspend fun saveConsent(
        consent: ServiceConsent,
        documents: List<ConsentDocument>,
    ): ApiResult<ConsentSaveResult> {
        savedDocuments += documents
        beforeResult()
        return saveResult
    }
}
