package com.itdam.app.data.fake

import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.rule.toInput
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

            checks.setChecked(today, listOf(MedicationCheckKey(MedicationTimeSlot.AS_NEEDED, created.id, asNeededId)), checked = true)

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

    private suspend fun update(
        bundle: MedicationBundle,
        name: String = bundle.name,
        startDate: LocalDate = bundle.startDate,
        medications: List<MedicationInput>,
    ): MedicationBundle =
        assertNotNull(
            bundles
                .updateBundle(
                    bundle.id,
                    MedicationBundleInput(name = name, startDate = startDate, isNotificationEnabled = true, medications = medications),
                ).getOrNull(),
        )

    @Test
    fun updatedBundle_appliesFromTodayAndKeepsPastRecords() =
        runTest {
            val yesterday = LocalDate(2026, 12, 21)
            val created = create(daily, startDate = yesterday)
            val medicationId = created.medications.single().id
            checks.setChecked(yesterday, listOf(MedicationCheckKey(MedicationTimeSlot.DINNER, created.id, medicationId)), checked = true)

            // 아침 · 저녁에 먹던 약을 점심에만 먹도록 바꾸고 약을 하나 더함
            val lunch = daily.copy(id = medicationId, timeSlots = setOf(MedicationTimeSlot.LUNCH))
            val updated = update(created, name = "바꾼 이름", medications = listOf(lunch, daily.copy(name = "가상약Y정")))

            assertEquals(medicationId, updated.medications.first().id)
            assertEquals("바꾼 이름", bundles.getBundle(created.id).getOrNull()?.name)
            assertNotNull(updated.on(today, MedicationTimeSlot.LUNCH))
            assertNull(updated.on(yesterday, MedicationTimeSlot.LUNCH))
            val pastDinner = assertNotNull(updated.on(yesterday, MedicationTimeSlot.DINNER))
            assertTrue(pastDinner.medications.single().isChecked)
        }

    @Test
    fun updatedStartDate_correctsPastDatesToo() =
        runTest {
            val created = create(daily.copy(days = null), startDate = LocalDate(2026, 12, 21))

            val updated = update(created, startDate = LocalDate(2026, 12, 19), medications = created.medications.map { it.toInput() })

            assertNotNull(updated.on(LocalDate(2026, 12, 19), MedicationTimeSlot.MORNING))
            assertNull(updated.on(LocalDate(2026, 12, 18), MedicationTimeSlot.MORNING))
        }

    @Test
    fun updatingTwiceInOneDay_keepsRecordBeforeFirstChange() =
        runTest {
            val yesterday = LocalDate(2026, 12, 21)
            val created = create(daily, startDate = yesterday)
            val id = created.medications.single().id

            update(created, medications = listOf(daily.copy(id = id, timeSlots = setOf(MedicationTimeSlot.LUNCH))))
            update(created, medications = listOf(daily.copy(id = id, timeSlots = setOf(MedicationTimeSlot.BEDTIME))))

            assertNotNull(created.on(yesterday, MedicationTimeSlot.MORNING))
            assertNull(created.on(today, MedicationTimeSlot.LUNCH))
            assertNotNull(created.on(today, MedicationTimeSlot.BEDTIME))
        }

    @Test
    fun updateMedication_changesOnlyThatOne() =
        runTest {
            val created = create(daily, asNeeded)
            val target = created.medications.first()

            bundles.updateMedication(target.id, target.toInput().copy(dose = "2정"))

            val medications = assertNotNull(bundles.getBundle(created.id).getOrNull()).medications
            assertEquals(listOf("2정", "1정"), medications.map { it.dose })
            assertEquals(created.medications.map { it.id }, medications.map { it.id })
        }

    @Test
    fun changingDeletedBundle_fails() =
        runTest {
            val created = create(daily)
            bundles.deleteBundle(created.id)

            assertNull(bundles.getBundle(created.id).getOrNull())
            assertNull(bundles.updateMedication(created.medications.single().id, daily).getOrNull())
        }
}
