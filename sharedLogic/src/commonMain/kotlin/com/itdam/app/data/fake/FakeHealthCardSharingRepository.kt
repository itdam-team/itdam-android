package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.HealthCardSharingSettings
import com.itdam.app.domain.repository.HealthCardSharingRepository

/**
 * 가짜 공개 설정 저장소, 값은 [FakeHealthCardSharingStore]에 두어 QR 발급과 함께 씀
 * 임시 - 공개 설정 API 배포되면 실제 저장소로 교체
 */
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

    override suspend fun agreeToDoctorView(): ApiResult<Unit> {
        store.agree()
        return ApiResult.Success(Unit)
    }

    override suspend fun withdrawDoctorViewConsent(): ApiResult<Unit> {
        store.withdraw()
        return ApiResult.Success(Unit)
    }
}
