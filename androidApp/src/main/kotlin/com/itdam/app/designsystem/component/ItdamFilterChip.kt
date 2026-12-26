package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.AnnotatedString
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 목록 위의 칩 하나, 고른 칩은 파랑 바탕 · 안 고른 칩은 흰 바탕이고 [hasBorder]면 테두리도 둠
 * 누르는 동안의 바탕색은 [ItdamChip]과 같음
 * 회색 바탕 화면에서 목록을 걸러 볼 때 사용 (High fi 03-01 · 06-04 칩 줄)
 */
@Composable
internal fun ItdamFilterChip(
    selected: Boolean,
    role: Role,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasBorder: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.full)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val background =
        when {
            selected -> if (isPressed) colors.bgBrandPressed else colors.bgBrand
            else -> if (isPressed) colors.bgSurfaceSubtle else colors.bgSurface
        }
    Row(
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .clip(shape)
                .selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = role,
                    onClick = onClick,
                ).background(background, shape)
                .then(if (hasBorder) Modifier.border(BorderWidth, colors.borderDefault, shape) else Modifier)
                // High fi 위아래 7 · 좌우 15를 디자인 시스템 sm · lg로 맞춤
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs),
        content = content,
    )
}

/** 하나만 고르는 탭 칩, 글자만 있는 [ItdamFilterChip] */
@Composable
internal fun ItdamTabChip(
    text: AnnotatedString,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ItdamFilterChip(selected = selected, role = Role.RadioButton, onClick = onClick, modifier = modifier) {
        Text(
            text = text,
            style = ItdamTheme.typography.medium14,
            color = if (selected) ItdamTheme.colors.textOnColor else ItdamTheme.colors.textSecondary,
        )
    }
}

private val PreviewTabs = listOf("전체", "복약", "진료")

@ComponentPreviews
@Composable
private fun ItdamTabChipPreview() {
    ComponentPreviewSurface {
        Row(
            modifier = Modifier.background(ItdamTheme.colors.bgCanvas).padding(ItdamTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            PreviewTabs.forEachIndexed { index, tab -> ItdamTabChip(text = AnnotatedString(tab), selected = index == 0, onClick = {}) }
        }
    }
}
