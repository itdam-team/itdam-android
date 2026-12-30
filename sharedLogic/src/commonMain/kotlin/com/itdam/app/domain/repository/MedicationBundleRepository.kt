package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput

/** 등록한 약 묶음 조회 · 등록 · 수정 · 삭제, 수정과 삭제는 오늘부터 적용하고 어제까지의 복약 기록은 남김 */
public interface MedicationBundleRepository {
    /** 등록한 약 묶음 목록 조회 */
    public suspend fun getBundles(): ApiResult<List<MedicationBundle>>

    /** 묶음 하나 조회 */
    public suspend fun getBundle(bundleId: String): ApiResult<MedicationBundle>

    /** 묶음과 그 안의 약을 한 번에 등록, 필요할 때 먹는 약만 든 묶음은 알림을 끈 것으로 저장 */
    public suspend fun createBundle(input: MedicationBundleInput): ApiResult<MedicationBundle>

    /**
     * 묶음 전체 수정, id가 있는 약은 고치고 없는 약은 추가하며 목록에서 빠진 약은 뺌
     * 먹기 시작한 날은 잘못 적은 것을 바로잡는 값으로 보고 지난 날짜에도 반영
     */
    public suspend fun updateBundle(
        bundleId: String,
        input: MedicationBundleInput,
    ): ApiResult<MedicationBundle>

    /** 묶음은 그대로 두고 약 하나만 수정 */
    public suspend fun updateMedication(
        medicationId: String,
        input: MedicationInput,
    ): ApiResult<Medication>

    /** 묶음 삭제, 묶음 안의 약도 함께 삭제하고 어제까지의 복약 기록은 남김 */
    public suspend fun deleteBundle(bundleId: String): ApiResult<Unit>
}
