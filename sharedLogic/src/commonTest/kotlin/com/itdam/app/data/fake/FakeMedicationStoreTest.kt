package com.itdam.app.data.fake

import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledBundle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** 약 묶음 저장소에서 등록하고 지운 것이 복약 체크 저장소에 그대로 나오는지 확인 */
class FakeMedicationStoreTest {
    // 앱 기준 시간대로 2026-12-22 10:00
    private val today = LocalDate(2026, 12, 22)
    private val store = FakeMedicationStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z")))
    private val bundles = FakeMedicationBundleRepository(store)
    private val checks = FakeMedicationCheckRepository(store)

    private val twice = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.DINNER)
    private val daily = MedicationInput(name = "가상약X정", dose = "1정", timeSlots = twice, days = 3)
    private val asNeeded = MedicationInput(name = "예시진통정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.AS_NEEDED))

    private suspend fun create(
        vararg medications: MedicationInput,
        startDate: LocalDate = today,
        isNotificationEnabled: Boolean = true,
    ): MedicationBundle =
        assertNotNull(
            bundles
                .createBundle(
                    MedicationBundleInput(
                        name = "새 약",
                        startDate = startDate,
                        isNotificationEnabled = isNotificationEnabled,
                        medications = medications.toList(),
                    ),
                ).getOrNull(),
        )

    private suspend fun MedicationBundle.on(
        date: LocalDate,
        slot: MedicationTimeSlot,
    ): ScheduledBundle? =
        checks
            .getDailyChecks(date)
            .getOrNull()
            ?.timeSlots
            ?.firstOrNull { it.timeSlot == slot }
            ?.bundles
            ?.firstOrNull { it.id == id }

    @Test
    fun createdBundle_appearsInItsTimeSlotsUntilEndDate() =
        runTest {
            val created = create(daily)

            assertTrue(created in bundles.getBundles().getOrNull().orEmpty())
            assertNotNull(created.on(today, MedicationTimeSlot.MORNING))
            assertNull(created.on(today, MedicationTimeSlot.LUNCH))
            assertNotNull(created.on(today, MedicationTimeSlot.DINNER))
            assertNull(created.on(LocalDate(2026, 12, 21), MedicationTimeSlot.MORNING))
            assertNotNull(created.on(LocalDate(2026, 12, 24), MedicationTimeSlot.MORNING))
            assertNull(created.on(LocalDate(2026, 12, 25), MedicationTimeSlot.MORNING))
        }

    @Test
    fun createdBundle_countsEachTimeSlotInProgress() =
        runTest {
            val before =
                checks
                    .getProgress(today, today)
                    .getOrNull()
                    ?.single()
                    ?.plannedCount ?: 0

            create(daily, asNeeded)

            assertEquals(
                before + 2,
                checks
                    .getProgress(today, today)
                    .getOrNull()
                    ?.single()
                    ?.plannedCount,
            )
        }

    @Test
    fun asNeededCheck_isSharedByAllTimeSlotsOfTheDay() =
        runTest {
            val created = create(daily, asNeeded)
            val asNeededId = created.medications.last().id

            checks.setChecked(today, listOf(MedicationCheckKey(MedicationTimeSlot.MORNING, created.id, asNeededId)), checked = true)

            val dinner = assertNotNull(created.on(today, MedicationTimeSlot.DINNER))
            assertTrue(dinner.medications.single { it.id == asNeededId }.isChecked)
            assertFalse(dinner.medications.first { it.id != asNeededId }.isChecked)
        }

    @Test
    fun asNeededOnlyBundle_hasOwnPlaceAndNoNotification() =
        runTest {
            val created = create(asNeeded, isNotificationEnabled = true)

            assertFalse(created.isNotificationEnabled)
            assertNotNull(created.on(today, MedicationTimeSlot.AS_NEEDED))
            assertNull(created.on(today, MedicationTimeSlot.MORNING))
        }

    @Test
    fun deletedBundle_disappearsFromTodayButKeepsPastRecords() =
        runTest {
            val yesterday = LocalDate(2026, 12, 21)
            val created = create(daily, startDate = yesterday)

            bundles.deleteBundle(created.id)

            assertFalse(created in bundles.getBundles().getOrNull().orEmpty())
            assertNull(created.on(today, MedicationTimeSlot.MORNING))
            assertNotNull(created.on(yesterday, MedicationTimeSlot.MORNING))
        }
}
