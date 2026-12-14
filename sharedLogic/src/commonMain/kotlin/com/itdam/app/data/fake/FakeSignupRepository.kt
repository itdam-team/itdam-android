package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.ServiceConsent
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.SignupRepository

/**
 * 가짜 가입 저장소, 동의와 기본 정보를 저장하면 가짜 계정의 가입 단계를 다음 단계로 올림
 * 임시 - 가입 API 명세 확정되면 실제 저장소로 교체
 */
public class FakeSignupRepository(
    private val account: FakeAccount,
) : SignupRepository {
    override suspend fun saveConsent(consent: ServiceConsent): ApiResult<Unit> {
        if (account.accountStage == SignupStage.CONSENT_PENDING) {
            account.accountStage = SignupStage.BASIC_INFO_PENDING
        }
        return ApiResult.Success(Unit)
    }

    override suspend fun saveBasicInfo(info: BasicInfo): ApiResult<Unit> {
        account.basicInfo = info
        account.accountStage = SignupStage.COMPLETED
        return ApiResult.Success(Unit)
    }

    override suspend fun getBasicInfo(): ApiResult<BasicInfo?> = ApiResult.Success(account.basicInfo)
}
