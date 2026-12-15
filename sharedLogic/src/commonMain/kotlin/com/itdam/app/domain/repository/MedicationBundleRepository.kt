package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.MedicationBundle

/** 등록한 약 묶음 조회와 삭제 */
public interface MedicationBundleRepository {
    /** 등록한 약 묶음 목록 조회 */
    public suspend fun getBundles(): ApiResult<List<MedicationBundle>>

    /** 묶음 삭제, 묶음 안의 약도 함께 삭제 */
    public suspend fun deleteBundle(bundleId: String): ApiResult<Unit>
}
