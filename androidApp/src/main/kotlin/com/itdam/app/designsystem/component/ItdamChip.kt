package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 둥근 칩, [onClick]이 있으면 눌러서 고르는 칩이고 없으면 표시만 하는 칩 (High fi 칩 md 기준)
 * 고르지 않은 칩은 옅은 회색 바탕, 고른 칩은 bg/brand 바탕에 흰 글자로 채우고 테두리는 두지 않음
 * [role]은 여러 개를 고르는 칩이면 Checkbox, 하나만 고르는 묶음이면 RadioButton
 */
@Composable
internal fun ItdamChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    role: Role = Role.Checkbox,
    onClick: (() -> Unit)? = null,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.full)
    val clickModifier =
        if (onClick == null) {
            Modifier
        } else {
            // 칩은 작게 보이되 누르는 영역은 최소 크기를 지킴
            Modifier
                .minimumInteractiveComponentSize()
                .selectable(selected = selected, role = role, onClick = onClick)
        }
    Box(
        modifier =
            modifier
                .then(clickModifier)
                .clip(shape)
                .background(if (selected) colors.bgBrand else colors.bgCanvas, shape)
                // High fi 칩 높이 34 · 좌우 15를 디자인 시스템 간격 sm · lg로 맞춤 (2026-12-15 사용자 결정)
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ItdamTheme.typography.medium14,
            color = if (selected) colors.textOnColor else colors.textSecondary,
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
        ItdamChip(text = PREVIEW_LABEL_CHIP)
    }
}
