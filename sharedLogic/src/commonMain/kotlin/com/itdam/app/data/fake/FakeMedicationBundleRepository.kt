package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.repository.MedicationBundleRepository

/**
 * 가짜 약 묶음 저장소, 약 등록 화면(#10) 전에도 01-12 목록을 볼 수 있도록 가상 묶음 두 개로 시작
 * 묶음 이름은 화면정의서 01-12 그림의 예시 값, 약 이름은 실제 약이 아닌 가상 이름
 * 임시 - 약 묶음 API 명세 확정되면 실제 저장소로 교체
 */
public class FakeMedicationBundleRepository : MedicationBundleRepository {
    private val bundles = sampleBundles.toMutableList()

    override suspend fun getBundles(): ApiResult<List<MedicationBundle>> = ApiResult.Success(bundles.toList())

    override suspend fun deleteBundle(bundleId: String): ApiResult<Unit> {
        bundles.removeAll { it.id == bundleId }
        return ApiResult.Success(Unit)
    }
}

private val sampleBundles =
    listOf(
        MedicationBundle(
            id = "sample-bundle-1",
            name = "감기약",
            isNotificationEnabled = true,
            medications =
                listOf(
                    Medication(name = "가상약A정", dose = "1정", timesPerDay = 3, days = 7),
                    Medication(name = "가상약B정 40mg", dose = "1정", timesPerDay = 3, days = 7),
                ),
        ),
        MedicationBundle(
            id = "sample-bundle-2",
            name = "고혈압약",
            isNotificationEnabled = true,
            medications =
                listOf(
                    Medication(name = "가상약C정", dose = "1정", timesPerDay = 1, days = null),
                    Medication(name = "가상약D정", dose = "1정", timesPerDay = 1, days = null),
                    Medication(name = "가상약E정", dose = "반 정", timesPerDay = 1, days = null),
                ),
        ),
    )
