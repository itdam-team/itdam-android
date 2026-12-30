package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.HealthCardSharingSettings

/** 05-03 의료진 열람 동의와 QR로 보여 줄 항목 */
public interface HealthCardSharingRepository {
    /** 05-03에 들어올 때와 05-01의 비공개 표시에 쓸 열람 동의 상태와 공개 항목 조회 */
    public suspend fun getSharingSettings(): ApiResult<HealthCardSharingSettings>

    /** 토글을 누를 때 공개 항목 전체 저장 */
    public suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit>

    /** 05-03에 들어올 때 의료진 열람 동의 문서의 현재 버전 조회 */
    public suspend fun getConsentDocumentVersion(): ApiResult<String>

    /** [동의하고 계속]을 누를 때 열람 동의 저장, [documentVersion]은 화면에 들어올 때 조회한 버전이고 그사이 문서가 바뀌었으면 저장하지 않음 */
    public suspend fun agreeToDoctorView(documentVersion: String): ApiResult<ConsentSaveResult>

    /** 동의 철회를 확인할 때 철회와 유효한 열람 링크 폐기 */
    public suspend fun withdrawDoctorViewConsent(): ApiResult<Unit>
}
