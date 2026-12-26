package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme

/** 디자인 시스템 버튼 종류, 피그마 디자인 시스템 프레임의 Primary · Secondary · Text와 High fi 팝업 왼쪽의 검정 Inverse */
internal enum class ItdamButtonType { Primary, Secondary, Text, Inverse }

/** 디자인 시스템 버튼 크기, 피그마 Component의 lg · sm (카드 안의 작은 버튼은 sm) */
internal enum class ItdamButtonSize { Large, Small }

/** 디자인 시스템 Secondary 버튼의 테두리 굵기 */
private val SecondaryBorderWidth = 2.dp

/** sm 버튼의 보이는 높이, 누르는 영역은 [MinTouchSize] 유지 */
private val SmallButtonHeight = 32.dp

/** Primary 버튼의 꺼진 바탕, 맞는 색 역할이 없어 원색 primary100을 씀 */
private val PrimaryDisabledContainer = ItdamPalette.primary100

/**
 * 디자인 시스템 버튼, [type]별 기본 · 눌림 · 비활성 모양 표시
 * 눌림 모양은 디자인 시스템 색으로 그리고 물결 효과를 쓰지 않음
 * [size]가 Small이면 보이는 크기만 작아지고 누르는 영역은 48dp 유지
 */
@Composable
internal fun ItdamButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: ItdamButtonType = ItdamButtonType.Primary,
    enabled: Boolean = true,
    size: ItdamButtonSize = ItdamButtonSize.Large,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val colors = buttonColors(type = type, enabled = enabled, isPressed = isPressed, theme = ItdamTheme.colors)
    val shape = RoundedCornerShape(if (size == ItdamButtonSize.Small) ItdamTheme.radius.sm else ItdamTheme.radius.md)

    Box(
        modifier =
            modifier
                .then(
                    if (size == ItdamButtonSize.Small) {
                        Modifier.minimumInteractiveComponentSize().heightIn(min = SmallButtonHeight)
                    } else {
                        Modifier.heightIn(min = MinTouchSize)
                    },
                ).clip(shape)
                .background(colors.container, shape)
                .then(
                    if (colors.border == null) Modifier else Modifier.border(SecondaryBorderWidth, colors.border, shape),
                ).clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ).then(
                    if (size == ItdamButtonSize.Small) {
                        Modifier.padding(horizontal = ItdamTheme.spacing.md, vertical = ItdamTheme.spacing.xs)
                    } else {
                        Modifier.padding(ItdamTheme.spacing.lg)
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = if (size == ItdamButtonSize.Small) ItdamTheme.typography.semiBold12 else ItdamTheme.typography.semiBold16,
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
// Primary의 꺼진 바탕만 High fi 화면을 따라 옅은 브랜드 색
// Primary · Inverse의 눌림 색은 피그마 Component의 파랑 · 검정 버튼 Pressed 값
// Inverse의 기본 색은 High fi 팝업의 색을 쓰고, 꺼진 색은 검정 추가 버튼과 같게 둠
private fun buttonColors(
    type: ItdamButtonType,
    enabled: Boolean,
    isPressed: Boolean,
    theme: ItdamColors,
): ButtonColors =
    when (type) {
        ItdamButtonType.Primary -> {
            ButtonColors(
                container =
                    when {
                        !enabled -> PrimaryDisabledContainer
                        isPressed -> theme.bgBrandPressed
                        else -> theme.bgBrand
                    },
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

        ItdamButtonType.Inverse -> {
            ButtonColors(
                container =
                    when {
                        !enabled -> theme.bgCanvas
                        isPressed -> InversePressedColor
                        else -> theme.bgInverse
                    },
                content = if (enabled) theme.textOnColor else theme.textTertiary,
            )
        }
    }

private const val PREVIEW_TEXT = "다음"
private const val PREVIEW_SMALL_TEXT = "수정하기"

@ComponentPreviews
@Composable
private fun ItdamButtonPreview() {
    ComponentPreviewSurface {
        ItdamButtonType.entries.forEach { type ->
            ItdamButton(text = PREVIEW_TEXT, onClick = {}, type = type, modifier = Modifier.fillMaxWidth())
            ItdamButton(text = PREVIEW_TEXT, onClick = {}, type = type, enabled = false, modifier = Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
            ItdamButtonType.entries.forEach { type ->
                ItdamButton(text = PREVIEW_SMALL_TEXT, onClick = {}, type = type, size = ItdamButtonSize.Small)
            }
            ItdamButton(
                text = PREVIEW_SMALL_TEXT,
                onClick = {},
                type = ItdamButtonType.Secondary,
                enabled = false,
                size = ItdamButtonSize.Small,
            )
        }
    }
}
