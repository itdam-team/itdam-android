package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import com.itdam.app.designsystem.theme.ItdamPalette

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
    val isPressed by interactionSource.collectIsPressedAsState()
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
