package com.itdam.app.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 선택지 중 하나를 고르는 칩 묶음 (예: 있어요 / 없어요)
 * High fi처럼 [ItdamChip] 모양으로 그리고, 고른 칩은 bg/brand로 채우며 폭이 모자라면 다음 줄로 넘김
 * [enabled]가 거짓이면 고른 칩을 그대로 보여 주되 누를 수 없음
 */
@Composable
internal fun <T> ItdamChoiceGroup(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FlowRow(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        options.forEach { option ->
            ItdamChip(
                text = label(option),
                selected = option == selected,
                role = Role.RadioButton,
                enabled = enabled,
                onClick = { onSelect(option) },
            )
        }
    }
}

private val previewOptions = listOf("있어요", "없어요", "건너뛰기")

@ComponentPreviews
@Composable
private fun ItdamChoiceGroupPreview() {
    ComponentPreviewSurface {
        ItdamChoiceGroup(options = previewOptions, selected = previewOptions.first(), onSelect = {}, label = { it })
        ItdamChoiceGroup(options = previewOptions, selected = null, onSelect = {}, label = { it })
        ItdamChoiceGroup(options = previewOptions, selected = previewOptions.first(), onSelect = {}, label = { it }, enabled = false)
    }
}
