package com.itdam.app.designsystem.component

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DragSheetStateTest {
    private var collapsedCount = 0

    private fun TestScope.sheet(startsExpanded: Boolean = false) =
        DragSheetState(
            scope = CoroutineScope(coroutineContext + TestFrameClock(this)),
            flingVelocity = FLING_VELOCITY,
            startsExpanded = startsExpanded,
            onCollapsed = { collapsedCount++ },
        ).apply {
            collapsedHeight = COLLAPSED_HEIGHT
            updateExpandedHeight(EXPANDED_HEIGHT)
        }

    @Test
    fun settlesExpanded_followsFlingOrHalf() {
        assertTrue(settlesExpanded(progress = 0.51f, upwardVelocity = 0f, FLING_VELOCITY))
        assertFalse(settlesExpanded(progress = 0.5f, upwardVelocity = 0f, FLING_VELOCITY))
        // 덜 끌었어도 빠르게 밀면 민 쪽으로
        assertTrue(settlesExpanded(progress = 0.1f, upwardVelocity = FLING_VELOCITY, FLING_VELOCITY))
        assertFalse(settlesExpanded(progress = 0.9f, upwardVelocity = -FLING_VELOCITY, FLING_VELOCITY))
    }

    @Test
    fun dragBy_followsFingerWithinRange() =
        runTest {
            val sheet = sheet()

            assertEquals(-300f, sheet.dragBy(-300f))
            assertEquals(COLLAPSED_HEIGHT + 300f, sheet.visibleHeight)

            // 펼친 자리와 접힌 자리를 넘지 않음
            assertEquals(-600f, sheet.dragBy(-1000f))
            assertEquals(EXPANDED_HEIGHT, sheet.visibleHeight)
            assertEquals(900f, sheet.dragBy(5000f))
            assertEquals(COLLAPSED_HEIGHT, sheet.visibleHeight)
        }

    @Test
    fun shortDrag_returnsWithoutEverExpanding() =
        runTest {
            val sheet = sheet()

            sheet.dragBy(-200f)
            assertFalse(sheet.isExpanded)
            sheet.settle(velocity = 0f)

            assertFalse(sheet.isExpanded)
            assertEquals(COLLAPSED_HEIGHT, sheet.visibleHeight)
            assertEquals(1, collapsedCount)
        }

    @Test
    fun longDrag_isExpandedOnlyAfterItStops() =
        runTest {
            val sheet = sheet()

            sheet.dragBy(-700f)
            assertFalse(sheet.isExpanded)
            sheet.settle(velocity = 0f)

            assertTrue(sheet.isExpanded)
            assertEquals(1f, sheet.progress)
            assertEquals(0, collapsedCount)
        }

    @Test
    fun expand_waitsUntilHeightIsKnown() =
        runTest {
            val sheet =
                DragSheetState(
                    scope = CoroutineScope(coroutineContext + TestFrameClock(this)),
                    flingVelocity = FLING_VELOCITY,
                    startsExpanded = false,
                    onCollapsed = { collapsedCount++ },
                )
            sheet.collapsedHeight = COLLAPSED_HEIGHT

            sheet.expand()
            advanceUntilIdle()
            assertFalse(sheet.isExpanded)

            sheet.updateExpandedHeight(EXPANDED_HEIGHT)
            advanceUntilIdle()
            assertTrue(sheet.isExpanded)
            assertEquals(EXPANDED_HEIGHT, sheet.visibleHeight)
        }

    @Test
    fun heightChangeWhileExpanded_keepsExpanded() =
        runTest {
            val sheet = sheet(startsExpanded = true)

            sheet.updateExpandedHeight(EXPANDED_HEIGHT + 200f)

            assertTrue(sheet.isExpanded)
            assertEquals(EXPANDED_HEIGHT + 200f, sheet.visibleHeight)
        }

    @Test
    fun grabbingWhileCollapsing_doesNotReportCollapsed() =
        runTest {
            val sheet = sheet(startsExpanded = true)

            sheet.collapse()
            delay(FRAME_MILLIS * 3)
            sheet.dragBy(-EXPANDED_HEIGHT)
            sheet.settle(velocity = 0f)

            assertTrue(sheet.isExpanded)
            assertEquals(0, collapsedCount)
        }

    @Test
    fun moving_endsSoonAfterItLooksDone() =
        runTest {
            // 실제 휴대폰에서 시트가 움직이는 거리
            val sheet = sheet()
            sheet.updateExpandedHeight(PHONE_SHEET_HEIGHT)

            sheet.expand()
            advanceTimeBy(MAX_MOVE_MILLIS)
            assertTrue(sheet.isExpanded)

            sheet.collapse()
            assertTrue(sheet.isCollapsing)
            advanceTimeBy(MAX_MOVE_MILLIS)
            assertFalse(sheet.isCollapsing)
            assertEquals(1, collapsedCount)
        }

    @Test
    fun leftoverScroll_movesSheetOnlyWhileTouching() =
        runTest {
            val sheet = sheet(startsExpanded = true)
            val connection = DragSheetScrollConnection(sheet)
            val leftover = Offset(x = 0f, y = 200f)

            // 휠이나 화면 읽기의 스크롤
            assertEquals(Offset.Zero, connection.onPostScroll(Offset.Zero, leftover, NestedScrollSource.UserInput))
            assertTrue(sheet.isExpanded)

            connection.isTouchScroll = true
            assertEquals(leftover, connection.onPostScroll(Offset.Zero, leftover, NestedScrollSource.UserInput))
            assertEquals(EXPANDED_HEIGHT - 200f, sheet.visibleHeight)

            // 손을 떼면 제자리로 돌아가고 다음 스크롤은 다시 내용만 움직임
            connection.onPreFling(Velocity.Zero)
            assertTrue(sheet.isExpanded)
            assertFalse(connection.isTouchScroll)
        }

    /** 가상 시간으로 한 프레임씩 넘기는 시계 */
    private class TestFrameClock(
        private val testScope: TestScope,
    ) : MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R {
            delay(FRAME_MILLIS)
            return onFrame(testScope.testScheduler.currentTime * NANOS_PER_MILLI)
        }
    }

    private companion object {
        const val COLLAPSED_HEIGHT = 100f
        const val EXPANDED_HEIGHT = 1000f
        const val FLING_VELOCITY = 300f
        const val PHONE_SHEET_HEIGHT = 2000f
        const val MAX_MOVE_MILLIS = 600L
        const val FRAME_MILLIS = 16L
        const val NANOS_PER_MILLI = 1_000_000L
    }
}
