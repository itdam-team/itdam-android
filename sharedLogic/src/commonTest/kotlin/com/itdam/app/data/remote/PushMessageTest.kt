package com.itdam.app.data.remote

import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.rule.notificationHomeDate
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 푸시에 담긴 값은 서버 명세 0.3.1의 형식을 따름 */
class PushMessageTest {
    private val today = LocalDate(year = 2026, month = 11, day = 20)
    private val yesterday = LocalDate(year = 2026, month = 11, day = 19)

    @Test
    fun medicationPush_opensItsDate() {
        val message =
            pushMessageOf(mapOf("type" to "MEDICATION", "notification_id" to "7", "target_date" to "2026-11-19", "slot" to "DINNER"))!!

        assertEquals(PushMessage(NotificationKind.MEDICATION, yesterday), message)
        assertEquals(yesterday, notificationHomeDate(message.kind, message.targetDate, today))
    }

    @Test
    fun visitPush_opensToday() {
        val message =
            pushMessageOf(mapOf("type" to "APPOINTMENT", "target_date" to "2026-11-19", "appointment_id" to "3"))!!

        assertEquals(NotificationKind.VISIT, message.kind)
        assertEquals(today, notificationHomeDate(message.kind, message.targetDate, today))
    }

    @Test
    fun unknownOrBrokenPush_doesNotFail() {
        assertNull(pushMessageOf(emptyMap()))
        assertNull(pushMessageOf(mapOf("type" to "MEDICATION_NO_CHECK", "target_date" to "2026-11-19")))

        val broken = pushMessageOf(mapOf("type" to "MEDICATION", "target_date" to "어제"))!!
        assertNull(broken.targetDate)
        assertEquals(today, notificationHomeDate(broken.kind, broken.targetDate, today))
    }
}
