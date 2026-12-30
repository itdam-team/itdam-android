package com.itdam.app.platform

import com.itdam.app.data.remote.PushMessage
import com.itdam.app.domain.model.NotificationKind
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OpenedPushTest {
    private val openedPush = OpenedPush()
    private val yesterday = PushMessage(NotificationKind.MEDICATION, LocalDate(year = 2026, month = 11, day = 19))
    private val today = PushMessage(NotificationKind.MEDICATION, LocalDate(year = 2026, month = 11, day = 20))

    @Test
    fun openedPush_staysUntilFinished() {
        openedPush.open(yesterday)
        assertEquals(yesterday, openedPush.message.value)

        openedPush.finish(yesterday)
        assertNull(openedPush.message.value)

        // 같은 푸시를 다시 눌러도 따라감
        openedPush.open(yesterday)
        assertEquals(yesterday, openedPush.message.value)
    }

    @Test
    fun finishingPrevious_keepsLastOpened() {
        openedPush.open(yesterday)
        openedPush.open(today)

        openedPush.finish(yesterday)

        assertEquals(today, openedPush.message.value)
    }

    @Test
    fun hold_lastsUntilEveryScreenReleases() {
        openedPush.hold()
        openedPush.hold()
        openedPush.release()
        assertTrue(openedPush.isHeld)

        openedPush.release()
        assertFalse(openedPush.isHeld)
    }
}
