package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.ConsentDocument
import com.itdam.app.domain.model.ConsentDocumentType
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.ServiceConsent
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.SignupRepository

/**
 * mock 저장소를 쓸 때의 가입, 동의와 기본 정보를 저장하면 가짜 계정의 가입 단계를 다음 단계로 올림
 * 문서는 전문 주소 없이 가상 버전만 돌려주고, 동의를 저장할 때 버전은 확인하지 않음
 */
public class FakeSignupRepository(
    private val account: FakeAccount,
) : SignupRepository {
    override suspend fun getConsentDocuments(): ApiResult<List<ConsentDocument>> =
        ApiResult.Success(ConsentDocumentType.entries.map { ConsentDocument(type = it, version = FAKE_VERSION, url = null) })

    override suspend fun saveConsent(
        consent: ServiceConsent,
        documents: List<ConsentDocument>,
    ): ApiResult<ConsentSaveResult> {
        if (account.accountStage == SignupStage.CONSENT_PENDING) {
            account.accountStage = SignupStage.BASIC_INFO_PENDING
        }
        return ApiResult.Success(ConsentSaveResult.SAVED)
    }

    override suspend fun saveBasicInfo(info: BasicInfo): ApiResult<Unit> {
        account.basicInfo = info
        account.accountStage = SignupStage.COMPLETED
        return ApiResult.Success(Unit)
    }

    override suspend fun getBasicInfo(): ApiResult<BasicInfo?> = ApiResult.Success(account.basicInfo)

    private companion object {
        const val FAKE_VERSION = "mock"
    }
}
