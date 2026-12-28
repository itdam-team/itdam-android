package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.repository.MedicationBundleRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

/** 서버에 등록한 약 묶음으로 복약 체크를 만드는 경우 확인 */
class FakeMedicationCheckRepositoryTest {
    private val today = LocalDate(2026, 12, 22)
    private val yesterday = LocalDate(2026, 12, 21)
    private val dayBefore = LocalDate(2026, 12, 20)
    private val bundles = ServerBundles()
    private val checks = FakeMedicationCheckRepository(bundleRepository = bundles)

    private val bundle =
        MedicationBundle(
            id = "7",
            name = "감기약",
            startDate = yesterday,
            isNotificationEnabled = true,
            medications =
                listOf(
                    Medication("70", "가상약X정", "1정", setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.DINNER), days = 2),
                    Medication("72", "예시진통정", "1정", setOf(MedicationTimeSlot.AS_NEEDED)),
                ),
        )

    @Test
    fun registeredEditedAndDeletedBundles_appearInChecks() =
        runTest {
            assertTrue(medicationsOn(today).isEmpty())

            bundles.saved = listOf(bundle)
            assertEquals(setOf("70", "72"), medicationsOn(today).map { it.id }.toSet())
            // 먹기 시작한 날 전에는 나오지 않음
            assertTrue(medicationsOn(dayBefore).isEmpty())

            bundles.saved = listOf(bundle.copy(medications = bundle.medications.take(1)))
            assertEquals(setOf("70"), medicationsOn(today).map { it.id }.toSet())

            bundles.saved = emptyList()
            assertTrue(medicationsOn(today).isEmpty())
        }

    @Test
    fun checks_startEmptyAndAreCountedInProgress() =
        runTest {
            bundles.saved = listOf(bundle)
            val morning = MedicationCheckKey(MedicationTimeSlot.MORNING, bundleId = "7", medicationId = "70")

            val saved = checks.setChecked(today, listOf(morning), checked = true)

            assertEquals(checks.getDailyChecks(today), saved)
            assertEquals(1, medicationsOn(today).count { it.isChecked })
            bundles.loadCount = 0
            assertEquals(
                listOf(
                    DailyMedicationProgress(dayBefore, plannedCount = 0, checkedCount = 0),
                    DailyMedicationProgress(yesterday, plannedCount = 2, checkedCount = 0),
                    DailyMedicationProgress(today, plannedCount = 2, checkedCount = 1),
                ),
                checks.getProgress(dayBefore, today).getOrNull(),
            )
            // 날짜마다 조회하지 않음
            assertEquals(1, bundles.loadCount)

            checks.reset()
            assertEquals(0, medicationsOn(today).count { it.isChecked })
        }

    @Test
    fun bundleLoadFailure_failsChecks() =
        runTest {
            bundles.isFailing = true
            val key = MedicationCheckKey(MedicationTimeSlot.MORNING, bundleId = "7", medicationId = "70")

            assertIs<ApiResult.NetworkError>(checks.getDailyChecks(today))
            assertIs<ApiResult.NetworkError>(checks.getProgress(yesterday, today))
            assertIs<ApiResult.NetworkError>(checks.setChecked(today, listOf(key), checked = true))
        }

    private suspend fun medicationsOn(date: LocalDate): List<ScheduledMedication> =
        checks
            .getDailyChecks(date)
            .getOrNull()!!
            .timeSlots
            .flatMap { slot -> slot.bundles.flatMap { it.medications } }

    /** 서버에 저장된 묶음 목록, 조회만 사용 */
    private class ServerBundles :
        MedicationBundleRepository by FakeMedicationBundleRepository(
            FakeMedicationStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))),
        ) {
        var saved: List<MedicationBundle> = emptyList()
        var isFailing = false
        var loadCount = 0

        override suspend fun getBundles(): ApiResult<List<MedicationBundle>> {
            loadCount++
            return if (isFailing) ApiResult.NetworkError(IllegalStateException()) else ApiResult.Success(saved)
        }
    }
}
