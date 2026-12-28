package com.itdam.app.data.remote

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.result.isNotFound
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.rule.asksMedicationNotification
import com.itdam.app.domain.rule.toInput
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.HttpStatusCode

/** 서버에 등록한 약 묶음과 약 저장 · 조회 */
internal class RemoteMedicationBundleRepository(
    private val client: HttpClient,
) : MedicationBundleRepository {
    override suspend fun getBundles(): ApiResult<List<MedicationBundle>> =
        safeApiCall<List<BundleResponse>> { client.get(BUNDLES_PATH) }.map { bundles -> bundles.map { it.toBundle() } }

    override suspend fun getBundle(bundleId: String): ApiResult<MedicationBundle> =
        safeApiCall<BundleResponse> { client.get("$BUNDLES_PATH/$bundleId") }.map { it.toBundle() }

    /** 묶음 등록, 저장은 됐는데 응답만 받지 못했으면 다시 눌러 두 번 등록되지 않도록 목록에서 찾아 돌려줌 */
    override suspend fun createBundle(input: MedicationBundleInput): ApiResult<MedicationBundle> {
        val result = postBundle(input)
        if (!result.mayHaveBeenSaved) return result
        val saved = getBundles().getOrNull()?.lastOrNull { it.isSavedFrom(input) }
        return if (saved != null) ApiResult.Success(saved) else result
    }

    /**
     * 묶음 전체 수정, 묶음은 있는데 안의 약이 서버에 없어 거절되면 그 약을 새 약으로 바꿔 한 번 더 저장
     * 다른 기기에서 먼저 뺀 약이 화면에 남아 있는 경우
     */
    override suspend fun updateBundle(
        bundleId: String,
        input: MedicationBundleInput,
    ): ApiResult<MedicationBundle> {
        val result = putBundle(bundleId, input)
        if (!result.isNotFound) return result
        val saved = getBundle(bundleId)
        if (saved !is ApiResult.Success) return saved
        val savedIds = saved.data.medications.map { it.id }
        return putBundle(bundleId, input.copy(medications = input.medications.map { it.copy(id = it.id?.takeIf(savedIds::contains)) }))
    }

    override suspend fun updateMedication(
        medicationId: String,
        input: MedicationInput,
    ): ApiResult<Medication> =
        safeApiCall<MedicationResponse> {
            client.put("$MEDICATIONS_PATH/$medicationId") { setBodyWithNulls(input.copy(id = null).toRequest()) }
        }.map { it.toMedication() }

    /** 묶음 삭제, 이미 없는 묶음이면 지운 것으로 봄 */
    override suspend fun deleteBundle(bundleId: String): ApiResult<Unit> {
        val result = safeApiCall<Unit> { client.delete("$BUNDLES_PATH/$bundleId") }
        return if (result.isNotFound) ApiResult.Success(Unit) else result
    }

    // 임시 - 글자 읽기 API 배포되면 교체, 사진으로 읽은 약도 읽기 번호가 없어 직접 입력한 것으로 보냄
    private suspend fun postBundle(input: MedicationBundleInput): ApiResult<MedicationBundle> =
        safeApiCall<BundleResponse> {
            client.post(BUNDLES_PATH) { setBodyWithNulls(input.toRequest(source = BundleSourceDto.MANUAL)) }
        }.map { it.toBundle() }

    private suspend fun putBundle(
        bundleId: String,
        input: MedicationBundleInput,
    ): ApiResult<MedicationBundle> =
        safeApiCall<BundleResponse> {
            client.put("$BUNDLES_PATH/$bundleId") { setBodyWithNulls(input.toRequest()) }
        }.map { it.toBundle() }

    private companion object {
        const val BUNDLES_PATH = "med-bundles"
        const val MEDICATIONS_PATH = "medications"
    }
}

/** 응답을 받지 못했거나 서버 앞단에서 끊겨 저장됐는지 알 수 없는 실패인지, 서버가 거절한 요청은 저장되지 않음 */
private val ApiResult<*>.mayHaveBeenSaved: Boolean
    get() =
        when (this) {
            is ApiResult.Success -> false
            is ApiResult.ServerError -> httpStatus >= HttpStatusCode.InternalServerError.value
            is ApiResult.NetworkError, is ApiResult.UnknownError -> true
        }

/** [input]을 저장한 묶음인지, 필요할 때 먹는 약만 든 묶음은 서버가 알림을 끄고 저장함 */
private fun MedicationBundle.isSavedFrom(input: MedicationBundleInput): Boolean =
    name == input.name &&
        startDate == input.startDate &&
        isNotificationEnabled == (input.isNotificationEnabled && asksMedicationNotification(input.medications)) &&
        medications.map { it.toInput().copy(id = null) } == input.medications.map { it.copy(id = null) }
