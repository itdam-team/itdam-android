package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 둥근 칩, [onClick]이 있으면 눌러서 고르는 칩이고 없으면 표시만 하는 칩 (High fi 칩 md 기준)
 * 고르지 않은 칩은 옅은 회색 바탕, 고른 칩은 bg/brand 바탕에 흰 글자로 채우고 테두리는 두지 않음
 * 누르는 동안 고르지 않은 칩은 한 단계 진한 회색, 고른 칩은 파란 버튼과 같은 눌림 색 바탕
 * [enabled]가 거짓이면 흐린 글자로 바꾸고 고른 칩은 회색 바탕, 입력 칸의 비활성 색과 같음 (High fi에 값 없음)
 * [role]은 여러 개를 고르는 칩이면 Checkbox, 하나만 고르는 묶음이면 RadioButton
 */
@Composable
internal fun ItdamChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    role: Role = Role.Checkbox,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.full)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectPressColorAsState()
    val clickModifier =
        if (onClick == null) {
            Modifier
        } else {
            // 칩은 작게 보이되 누르는 영역은 최소 크기를 지킴
            Modifier
                .minimumInteractiveComponentSize()
                .selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = role,
                    onClick = onClick,
                )
                // 한 글자 칩도 누르는 영역과 폭이 같아 다른 줄의 칩과 왼쪽 끝이 맞음
                .widthIn(min = MinTouchSize)
        }
    Box(
        modifier =
            modifier
                .then(clickModifier)
                .clip(shape)
                .background(
                    when {
                        !enabled -> if (selected) colors.bgSurfaceSubtle else colors.bgCanvas
                        selected -> if (isPressed) colors.bgBrandPressed else colors.bgBrand
                        else -> if (isPressed) colors.bgSurfaceSubtle else colors.bgCanvas
                    },
                    shape,
                )
                // High fi 칩 높이 34 · 좌우 15를 디자인 시스템 간격 sm · lg로 맞춤
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ItdamTheme.typography.medium14,
            color =
                when {
                    !enabled -> colors.textDisabled
                    selected -> colors.textOnColor
                    else -> colors.textSecondary
                },
        )
    }
}

private val previewChips = listOf("A", "B", "AB", "O")
private const val PREVIEW_SELECTED_CHIP = "AB"
private const val PREVIEW_LABEL_CHIP = "식후"

@ComponentPreviews
@Composable
private fun ItdamChipPreview() {
    ComponentPreviewSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
            previewChips.forEach { chip ->
                ItdamChip(text = chip, selected = chip == PREVIEW_SELECTED_CHIP, onClick = {})
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
            previewChips.forEach { chip ->
                ItdamChip(text = chip, selected = chip == PREVIEW_SELECTED_CHIP, enabled = false, onClick = {})
            }
        }
        ItdamChip(text = PREVIEW_LABEL_CHIP)
    }
}
