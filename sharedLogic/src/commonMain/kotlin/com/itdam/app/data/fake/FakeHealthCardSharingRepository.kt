package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.HealthCardSharingSettings
import com.itdam.app.domain.repository.HealthCardSharingRepository

/** mock 저장소를 쓸 때의 공개 설정, 값은 [FakeHealthCardSharingStore]에 두어 QR 발급과 함께 씀 */
public class FakeHealthCardSharingRepository(
    private val store: FakeHealthCardSharingStore,
) : HealthCardSharingRepository {
    override suspend fun getSharingSettings(): ApiResult<HealthCardSharingSettings> =
        ApiResult.Success(
            HealthCardSharingSettings(
                consentedOn = store.consentedOn,
                visibleItems = store.visibleItems,
                linkValidFor = FakeLinkValidFor,
                viewableFor = FakeViewableFor,
            ),
        )

    override suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit> {
        store.visibleItems = items
        return ApiResult.Success(Unit)
    }

    override suspend fun getConsentDocumentVersion(): ApiResult<String> = ApiResult.Success(FAKE_DOCUMENT_VERSION)

    override suspend fun agreeToDoctorView(documentVersion: String): ApiResult<ConsentSaveResult> {
        store.agree()
        return ApiResult.Success(ConsentSaveResult.SAVED)
    }

    override suspend fun withdrawDoctorViewConsent(): ApiResult<Unit> {
        store.withdraw()
        return ApiResult.Success(Unit)
    }
}

private const val FAKE_DOCUMENT_VERSION = "mock"
