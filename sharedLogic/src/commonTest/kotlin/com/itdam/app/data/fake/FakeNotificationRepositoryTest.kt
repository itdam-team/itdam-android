package com.itdam.app.data.fake

import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.NotificationKind
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class FakeNotificationRepositoryTest {
    // 앱 기준 시간대로 2026-11-20 13:00, 오늘은 아침과 점심 알림까지 받은 때
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T04:00:00Z"))
    private val repository = FakeNotificationRepository(timeProvider)

    @Test
    fun settings_startEnabledAndKeepSavedValues() =
        runTest {
            val initial = repository.getNotificationSettings().getOrNull()!!
            assertTrue(initial.isMedicationEnabled)
            assertTrue(initial.isVisitEnabled)
            assertEquals(LocalTime(hour = 18, minute = 30), initial.medicationTimes[MedicationTimeSlot.DINNER])

            repository.saveNotificationSettings(isMedicationEnabled = false, isVisitEnabled = true)

            val saved = repository.getNotificationSettings().getOrNull()!!
            assertFalse(saved.isMedicationEnabled)
            assertTrue(saved.isVisitEnabled)
            assertEquals(initial.medicationTimes, saved.medicationTimes)
        }

    @Test
    fun receivedNotifications_areLatestFirstAndNeverInTheFuture() =
        runTest {
            val notifications = repository.getReceivedNotifications(kind = null, cursor = null).getOrNull()!!.notifications

            assertEquals(notifications.sortedByDescending { it.sentAt }, notifications)
            assertTrue(notifications.all { it.sentAt <= timeProvider.now() })
            assertEquals(NotificationKind.entries.toSet(), notifications.map { it.kind }.toSet())
            assertEquals("점심 약 드실 시간이에요", notifications.first().title)
            assertEquals(LocalDate(year = 2026, month = 11, day = 20), notifications.first().targetDate)
        }
}
