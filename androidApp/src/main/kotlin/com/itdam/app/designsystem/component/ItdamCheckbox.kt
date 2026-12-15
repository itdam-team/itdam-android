package com.itdam.app.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 체크 상자, Material3 체크 상자에 디자인 시스템 색을 입힘
 * 체크되면 bg/brand, 안 되면 border/strong 테두리 (피그마에 값 없음, 2026-12-14 사용자 결정)
 * 줄 전체를 눌러 바꿀 때는 [onCheckedChange]를 비워 표시만 하고 줄에 toggleable을 둠
 */
@Composable
internal fun ItdamCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = ItdamTheme.colors
    Checkbox(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors =
            CheckboxDefaults.colors(
                checkedColor = colors.bgBrand,
                uncheckedColor = colors.borderStrong,
                checkmarkColor = colors.iconOnColor,
            ),
    )
}

@ComponentPreviews
@Composable
private fun ItdamCheckboxPreview() {
    ComponentPreviewSurface {
        Row {
            ItdamCheckbox(checked = true, onCheckedChange = {})
            ItdamCheckbox(checked = false, onCheckedChange = {})
        }
    }
}
