package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
 * 작은 테두리 칩, [onClick]이 있으면 눌러서 고르는 칩이고 없으면 표시만 하는 칩
 * 고른 칩은 선택 버튼과 같게 bg/brand로 채움 (피그마에 값 없음, 2026-12-13 사용자 결정)
 */
@Composable
internal fun ItdamChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)
    val clickModifier =
        if (onClick == null) {
            Modifier
        } else {
            // 칩은 작게 보이되 누르는 영역은 최소 크기를 지킴
            Modifier
                .minimumInteractiveComponentSize()
                .selectable(selected = selected, role = Role.Checkbox, onClick = onClick)
        }

    Box(
        modifier =
            modifier
                .then(clickModifier)
                .clip(shape)
                .background(if (selected) colors.bgBrand else colors.bgSurface, shape)
                .border(BorderWidth, if (selected) colors.borderBrand else colors.borderStrong, shape)
                .padding(horizontal = ItdamTheme.spacing.md, vertical = ItdamTheme.spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ItdamTheme.typography.medium14,
            color = if (selected) colors.textOnColor else colors.textPrimary,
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
