package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.repository.MedicationBundleRepository
import kotlinx.datetime.LocalDate

/**
 * 가짜 약 묶음 저장소, 오늘 기준 가상 묶음 두 개로 시작
 * 묶음 이름은 화면정의서 01-12 그림의 예시 값, 약 이름은 실제 약이 아닌 가상 이름
 * 임시 - 약 묶음 API 명세 확정되면 실제 저장소로 교체
 */
public class FakeMedicationBundleRepository(
    private val timeProvider: TimeProvider,
) : MedicationBundleRepository {
    private val bundles: MutableList<MedicationBundle> by lazy { sampleBundles(timeProvider.today()).toMutableList() }

    override suspend fun getBundles(): ApiResult<List<MedicationBundle>> = ApiResult.Success(bundles.toList())

    override suspend fun deleteBundle(bundleId: String): ApiResult<Unit> {
        bundles.removeAll { it.id == bundleId }
        return ApiResult.Success(Unit)
    }
}

private fun sampleBundles(today: LocalDate): List<MedicationBundle> =
    listOf(
        MedicationBundle(
            id = "sample-bundle-1",
            name = "감기약",
            startDate = today,
            isNotificationEnabled = true,
            medications =
                listOf(
                    Medication(id = "cold-a", name = "가상약A정", dose = "1정", timeSlots = threeTimes, days = 7),
                    Medication(id = "cold-b", name = "가상약B정 40mg", dose = "1정", timeSlots = threeTimes, days = 7),
                ),
        ),
        MedicationBundle(
            id = "sample-bundle-2",
            name = "고혈압약",
            startDate = today,
            isNotificationEnabled = true,
            medications =
                listOf(
                    Medication(id = "bp-c", name = "가상약C정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING)),
                    Medication(id = "bp-d", name = "가상약D정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING)),
                    Medication(id = "bp-e", name = "가상약E정", dose = "반 정", timeSlots = setOf(MedicationTimeSlot.MORNING)),
                ),
        ),
    )

private val threeTimes = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.LUNCH, MedicationTimeSlot.DINNER)
