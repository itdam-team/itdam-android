package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 선택지 중 하나를 고르는 선택 버튼 묶음 (예: 있어요 / 없어요 / 건너뛰기)
 * 고른 버튼은 bg/brand로 채우고, 폭이 모자라면 다음 줄로 넘김
 */
@Composable
internal fun <T> ItdamChoiceGroup(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        options.forEach { option ->
            ChoiceButton(
                text = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun ChoiceButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)

    Box(
        modifier =
            Modifier
                .heightIn(min = MinTouchSize)
                .clip(shape)
                .background(if (selected) colors.bgBrand else colors.bgSurface, shape)
                .border(BorderWidth, if (selected) colors.borderBrand else colors.borderStrong, shape)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = ItdamTheme.spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ItdamTheme.typography.semiBold16,
            color = if (selected) colors.textOnColor else colors.textPrimary,
        )
    }
}

private val previewOptions = listOf("있어요", "없어요", "건너뛰기")

@ComponentPreviews
@Composable
private fun ItdamChoiceGroupPreview() {
    ComponentPreviewSurface {
        ItdamChoiceGroup(options = previewOptions, selected = previewOptions.first(), onSelect = {}, label = { it })
        ItdamChoiceGroup(options = previewOptions, selected = null, onSelect = {}, label = { it })
    }
}
