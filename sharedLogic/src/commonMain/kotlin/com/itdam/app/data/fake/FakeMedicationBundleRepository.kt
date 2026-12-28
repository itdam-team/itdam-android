package com.itdam.app.data.fake

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.repository.MedicationBundleRepository

/** mock 저장소를 쓸 때의 약 묶음, [FakeMedicationStore]에 두어 복약 체크와 함께 씀 */
public class FakeMedicationBundleRepository(
    private val store: FakeMedicationStore,
) : MedicationBundleRepository {
    override suspend fun getBundles(): ApiResult<List<MedicationBundle>> = ApiResult.Success(store.bundles)

    override suspend fun getBundle(bundleId: String): ApiResult<MedicationBundle> =
        store.find(bundleId)?.let { ApiResult.Success(it) } ?: notFound()

    override suspend fun createBundle(input: MedicationBundleInput): ApiResult<MedicationBundle> = ApiResult.Success(store.create(input))

    override suspend fun updateBundle(
        bundleId: String,
        input: MedicationBundleInput,
    ): ApiResult<MedicationBundle> = store.update(bundleId, input)?.let { ApiResult.Success(it) } ?: notFound()

    override suspend fun updateMedication(
        medicationId: String,
        input: MedicationInput,
    ): ApiResult<Medication> = store.updateMedication(medicationId, input)?.let { ApiResult.Success(it) } ?: notFound()

    override suspend fun deleteBundle(bundleId: String): ApiResult<Unit> {
        store.delete(bundleId)
        return ApiResult.Success(Unit)
    }
}

private fun notFound(): ApiResult<Nothing> =
    ApiResult.ServerError(ApiError(code = ApiError.NOT_FOUND, message = NOT_FOUND_MESSAGE), httpStatus = NOT_FOUND_STATUS)

private const val NOT_FOUND_MESSAGE = "약 묶음이나 약을 찾을 수 없음"
private const val NOT_FOUND_STATUS = 404
