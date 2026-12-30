package com.itdam.app.designsystem.component

import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class PressColorTest {
    private val interactions = MutableSharedFlow<Interaction>()
    private val states = mutableListOf<Boolean>()

    @Test
    fun releasedImmediately_staysPressedForMinimumTime() =
        runTest {
            collectStates()
            val press = PressInteraction.Press(Offset.Zero)

            send(press)
            send(PressInteraction.Release(press))

            advanceTimeBy(MINIMUM_MILLIS - 1)
            runCurrent()
            assertEquals(listOf(true), states)

            advanceTimeBy(1)
            runCurrent()
            assertEquals(listOf(true, false), states)
        }

    @Test
    fun releasedAfterMinimumTime_endsImmediately() =
        runTest {
            collectStates()
            val press = PressInteraction.Press(Offset.Zero)

            send(press)
            advanceTimeBy(MINIMUM_MILLIS * 2)
            runCurrent()
            assertEquals(listOf(true), states)

            send(PressInteraction.Release(press))
            assertEquals(listOf(true, false), states)
        }

    @Test
    fun cancelled_endsWithoutHolding() =
        runTest {
            collectStates()
            val press = PressInteraction.Press(Offset.Zero)

            send(press)
            send(PressInteraction.Cancel(press))

            assertEquals(listOf(true, false), states)
        }

    @Test
    fun pressedAgainWhileHolding_doesNotEndInBetween() =
        runTest {
            collectStates()
            val first = PressInteraction.Press(Offset.Zero)
            val second = PressInteraction.Press(Offset.Zero)

            send(first)
            send(PressInteraction.Release(first))
            advanceTimeBy(MINIMUM_MILLIS / 2)
            send(second)

            // 첫 누름의 유지 시간이 지나도 두 번째 누름이 이어져 풀리지 않음
            advanceTimeBy(MINIMUM_MILLIS * 2)
            runCurrent()
            assertEquals(listOf(true, true), states)

            send(PressInteraction.Release(second))
            assertEquals(listOf(true, true, false), states)
        }

    private fun TestScope.collectStates() {
        backgroundScope.launch { interactions.holdPressed(MINIMUM_MILLIS).collect { states.add(it) } }
        runCurrent()
    }

    private suspend fun TestScope.send(interaction: Interaction) {
        interactions.emit(interaction)
        runCurrent()
    }

    private companion object {
        const val MINIMUM_MILLIS = 64L
    }
}
