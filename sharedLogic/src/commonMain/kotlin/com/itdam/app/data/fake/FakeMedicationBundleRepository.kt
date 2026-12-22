package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.repository.MedicationBundleRepository

/**
 * 가짜 약 묶음 저장소, 묶음은 [FakeMedicationStore]에 두어 복약 체크와 함께 씀
 * 임시 - 약 묶음 API 배포되면 실제 저장소로 교체
 */
public class FakeMedicationBundleRepository(
    private val store: FakeMedicationStore,
) : MedicationBundleRepository {
    override suspend fun getBundles(): ApiResult<List<MedicationBundle>> = ApiResult.Success(store.bundles)

    override suspend fun createBundle(input: MedicationBundleInput): ApiResult<MedicationBundle> = ApiResult.Success(store.create(input))

    override suspend fun deleteBundle(bundleId: String): ApiResult<Unit> {
        store.delete(bundleId)
        return ApiResult.Success(Unit)
    }
}
