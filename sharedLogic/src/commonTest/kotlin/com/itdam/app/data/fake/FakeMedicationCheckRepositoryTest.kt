package com.itdam.app.data.fake

import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class FakeMedicationCheckRepositoryTest {
    private val today = LocalDate(2026, 12, 22)
    private val store =
        FakeMedicationStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))).apply { bundles.forEach { delete(it.id) } }
    private val checks = FakeMedicationCheckRepository(store)

    private val daily = MedicationInput("가상약X정", "1정", setOf(MedicationTimeSlot.MORNING), MedicationTiming.AFTER_MEAL)
    private val asNeeded = MedicationInput("예시진통정", "1정", setOf(MedicationTimeSlot.AS_NEEDED), MedicationTiming.BEFORE_MEAL)

    @Test
    fun saving_returnsDayWithNewProgress() =
        runTest {
            val bundle = register(daily, asNeeded)
            val key = MedicationCheckKey(MedicationTimeSlot.MORNING, bundle.id, bundle.medications.first().id)

            val saved = checks.setChecked(today, listOf(key), checked = true).getOrNull()

            assertEquals(1, assertNotNull(saved).progress.checkedCount)
            assertEquals(checksOn(today), saved)
        }

    @Test
    fun timings_leaveOutAsNeededMedications() =
        runTest {
            register(daily, asNeeded)
            register(asNeeded)

            val timings = checksOn(today).timeSlots.associate { slot -> slot.timeSlot to slot.bundles.single().timings }

            assertEquals(
                mapOf(MedicationTimeSlot.MORNING to listOf(MedicationTiming.AFTER_MEAL), MedicationTimeSlot.AS_NEEDED to emptyList()),
                timings,
            )
        }

    @Test
    fun registeredMedication_isKnownOnDaysWithoutMedication() =
        runTest {
            assertFalse(checksOn(today).hasRegisteredMedication)

            register(daily)
            // 가상 약봉투도 시작하기 전이라 먹던 약이 하나도 없는 날
            val beforeStart = checksOn(LocalDate(2026, 10, 1))
            assertTrue(beforeStart.timeSlots.isEmpty())
            assertTrue(beforeStart.hasRegisteredMedication)
        }

    private suspend fun checksOn(date: LocalDate): DailyMedicationChecks = assertNotNull(checks.getDailyChecks(date).getOrNull())

    private fun register(vararg medications: MedicationInput) =
        store.create(MedicationBundleInput("감기약", startDate = today, isNotificationEnabled = false, medications = medications.toList()))
}
