package com.itdam.app.designsystem.component

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ItdamToastTest {
    @Test
    fun repeatedToasts_showOnlyTheLastOne() =
        runTest(UnconfinedTestDispatcher()) {
            val hostState = SnackbarHostState()

            val first = launch { hostState.showSaveFailedToast() }
            val second = launch { hostState.showSaveFailedToast() }
            val last = launch { hostState.showToast(LAST_MESSAGE) }

            // 앞의 토스트는 기다리지 않고 끝나고 마지막 토스트만 떠 있음
            assertTrue(first.isCompleted)
            assertTrue(second.isCompleted)
            assertFalse(last.isCompleted)
            assertEquals(LAST_MESSAGE, hostState.currentSnackbarData?.visuals?.message)

            hostState.currentSnackbarData?.dismiss()

            assertTrue(last.isCompleted)
            assertNull(hostState.currentSnackbarData)
        }

    private companion object {
        const val LAST_MESSAGE = "가상 문구"
    }
}
