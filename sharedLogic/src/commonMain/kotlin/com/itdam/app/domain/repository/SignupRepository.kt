package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.ConsentDocument
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.ServiceConsent

/** 가입 중 서비스 이용 동의와 기본 정보 저장 · 조회 */
public interface SignupRepository {
    /** 약관 · 방침 문서의 현재 버전과 전문 주소 조회, 로그인 전에도 조회 가능 */
    public suspend fun getConsentDocuments(): ApiResult<List<ConsentDocument>>

    /** 01-02 [동의하고 시작하기]를 누를 때 동의 저장, [documents]는 동의할 때 보여 준 문서이고 그 사이 바뀌었으면 저장하지 않음 */
    public suspend fun saveConsent(
        consent: ServiceConsent,
        documents: List<ConsentDocument>,
    ): ApiResult<ConsentSaveResult>

    /** 01-03 [다음]을 누를 때 기본 정보 저장 */
    public suspend fun saveBasicInfo(info: BasicInfo): ApiResult<Unit>

    /** 저장한 기본 정보 조회, 아직 입력하지 않았으면 null */
    public suspend fun getBasicInfo(): ApiResult<BasicInfo?>
}
