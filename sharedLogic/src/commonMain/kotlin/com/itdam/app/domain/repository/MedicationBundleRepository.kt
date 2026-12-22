package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput

/** 등록한 약 묶음 조회 · 등록 · 삭제 */
public interface MedicationBundleRepository {
    /** 등록한 약 묶음 목록 조회 */
    public suspend fun getBundles(): ApiResult<List<MedicationBundle>>

    /** 묶음과 그 안의 약을 한 번에 등록, 필요할 때 먹는 약만 든 묶음은 알림을 끈 것으로 저장 */
    public suspend fun createBundle(input: MedicationBundleInput): ApiResult<MedicationBundle>

    /** 묶음 삭제, 묶음 안의 약도 함께 삭제하고 어제까지의 복약 기록은 남김 */
    public suspend fun deleteBundle(bundleId: String): ApiResult<Unit>
}
