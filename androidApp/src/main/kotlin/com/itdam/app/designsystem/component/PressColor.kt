package com.itdam.app.designsystem.component

import android.view.ViewConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import com.itdam.app.designsystem.theme.ItdamPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

/** bg/inverse 검정 버튼의 눌림 바탕, 피그마 Component의 검정 버튼 Pressed 값이고 맞는 색 역할이 없어 원색을 씀 */
internal val InversePressedColor = ItdamPalette.gray700

/**
 * 바탕이 있는 버튼의 바탕과 누르기, 누르는 동안 물결 효과 없이 바탕을 [pressedColor]로 표시 (피그마 Component의 버튼 Pressed)
 * 눌림에 따라 글자색도 바꾸는 버튼은 [interactionSource]를 넘겨 눌림 상태를 함께 씀
 */
@Composable
internal fun Modifier.pressColorClickable(
    shape: Shape,
    color: Color,
    pressedColor: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
): Modifier {
    val isPressed by interactionSource.collectPressColorAsState()
    return this
        .clip(shape)
        .background(if (enabled && isPressed) pressedColor else color, shape)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
}

/**
 * 색으로 눌림을 표시하는 버튼 · 칩의 눌림 상태, 바로 손을 떼도 Android의 기본 눌림 시간만큼 유지
 * 스크롤 영역에서는 짧은 탭의 누름과 뗌이 한꺼번에 전달되어, collectIsPressedAsState로는 눌림 색이 그려지지 않음
 */
@Composable
internal fun InteractionSource.collectPressColorAsState(): State<Boolean> =
    remember(this) {
        interactions.holdPressed(minimumMillis = ViewConfiguration.getPressedStateDuration().toLong())
    }.collectAsState(initial = false)

/** 누르기 신호를 눌림 여부로 바꿈, 손을 떼도 누른 때부터 [minimumMillis]가 지날 때까지 눌림을 유지하고 취소되면 바로 풀림 */
internal fun Flow<Interaction>.holdPressed(minimumMillis: Long): Flow<Boolean> =
    channelFlow {
        val presses = mutableListOf<PressInteraction.Press>()
        var minimumHold: Job? = null
        var release: Job? = null
        collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    release?.cancel()
                    presses.add(interaction)
                    minimumHold = launch { delay(minimumMillis) }
                    send(true)
                }

                is PressInteraction.Release -> {
                    presses.remove(interaction.press)
                    if (presses.isEmpty()) {
                        val hold = minimumHold
                        release =
                            launch {
                                hold?.join()
                                send(false)
                            }
                    }
                }

                is PressInteraction.Cancel -> {
                    presses.remove(interaction.press)
                    if (presses.isEmpty()) {
                        release?.cancel()
                        send(false)
                    }
                }
            }
        }
    }
