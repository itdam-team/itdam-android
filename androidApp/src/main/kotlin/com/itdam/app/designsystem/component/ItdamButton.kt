package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamColors
import com.itdam.app.designsystem.theme.ItdamTheme

/** 디자인 시스템 버튼 종류, 피그마 디자인 시스템 프레임의 Primary · Secondary · Text */
internal enum class ItdamButtonType { Primary, Secondary, Text }

/** 디자인 시스템 Secondary 버튼의 테두리 굵기 */
private val SecondaryBorderWidth = 2.dp

/**
 * 디자인 시스템 버튼, [type]별 기본 · 눌림 · 비활성 모양 표시
 * Secondary · Text의 눌림 모양은 디자인 시스템 색으로 그리고 물결 효과를 쓰지 않음
 * Primary는 피그마의 눌림 색이 기본과 같아 물결 효과로 눌림 표시 (2026-12-14 사용자 결정)
 */
@Composable
internal fun ItdamButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: ItdamButtonType = ItdamButtonType.Primary,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val colors = buttonColors(type = type, enabled = enabled, isPressed = isPressed, theme = ItdamTheme.colors)
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    val indication = if (type == ItdamButtonType.Primary) ripple(color = colors.content) else null

    Box(
        modifier =
            modifier
                .heightIn(min = MinTouchSize)
                .clip(shape)
                .background(colors.container, shape)
                .then(
                    if (colors.border == null) Modifier else Modifier.border(SecondaryBorderWidth, colors.border, shape),
                ).clickable(
                    interactionSource = interactionSource,
                    indication = indication,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ).padding(ItdamTheme.spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ItdamTheme.typography.semiBold16,
            color = colors.content,
            textAlign = TextAlign.Center,
        )
    }
}

private data class ButtonColors(
    val container: Color,
    val content: Color,
    val border: Color? = null,
)

// 피그마 디자인 시스템 프레임의 버튼 9개(종류 3 × 상태 3) 색을 그대로 옮김
private fun buttonColors(
    type: ItdamButtonType,
    enabled: Boolean,
    isPressed: Boolean,
    theme: ItdamColors,
): ButtonColors =
    when (type) {
        ItdamButtonType.Primary -> {
            ButtonColors(
                container = if (enabled) theme.bgBrand else theme.bgDisabled,
                content = theme.textOnColor,
            )
        }

        ItdamButtonType.Secondary -> {
            when {
                !enabled -> ButtonColors(theme.bgSurface, theme.textTertiary, theme.borderStrong)
                isPressed -> ButtonColors(theme.bgBrandSubtle, theme.textBrand, theme.borderBrand)
                else -> ButtonColors(theme.bgSurface, theme.textBrand, theme.borderBrand)
            }
        }

        ItdamButtonType.Text -> {
            when {
                !enabled -> ButtonColors(Color.Transparent, theme.textDisabled)
                isPressed -> ButtonColors(theme.bgBrandSubtle, theme.textBrand)
                else -> ButtonColors(Color.Transparent, theme.textBrand)
            }
        }
    }

private const val PREVIEW_TEXT = "다음"

@ComponentPreviews
@Composable
private fun ItdamButtonPreview() {
    ComponentPreviewSurface {
        ItdamButtonType.entries.forEach { type ->
            ItdamButton(text = PREVIEW_TEXT, onClick = {}, type = type, modifier = Modifier.fillMaxWidth())
            ItdamButton(text = PREVIEW_TEXT, onClick = {}, type = type, enabled = false, modifier = Modifier.fillMaxWidth())
        }
    }
}
