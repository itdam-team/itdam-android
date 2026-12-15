package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamTheme

/** 달력 아이콘 크기, High fi 24 */
private val CalendarIconSize = 24.dp

/**
 * 눌러서 날짜를 고르는 날짜 칸, 입력 칸과 같은 모양에 오른쪽 달력 아이콘 표시 (High fi 날짜 Input 기준)
 * 글자를 직접 받지 않고 [onClick]으로 고르는 창을 열며, 고르는 방법(달력 · 연도 목록)은 쓰는 화면이 정함
 * [value]가 없으면 [placeholder]를 흐린 글자로 표시
 */
@Composable
internal fun ItdamDateField(
    value: String?,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val colors = ItdamTheme.colors
    val typography = ItdamTheme.typography
    val shape = RoundedCornerShape(ItdamTheme.radius.sm)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        label?.let { Text(text = it, style = typography.medium14, color = colors.textTertiary) }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchSize)
                    .clip(shape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                    .background(if (enabled) colors.bgCanvas else colors.bgSurfaceSubtle, shape)
                    .border(BorderWidth, colors.borderDefault, shape)
                    .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            Text(
                text = value ?: placeholder,
                style = typography.medium16,
                color = if (value != null && enabled) colors.textPrimary else colors.textDisabled,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            Icon(
                painter = painterResource(R.drawable.ic_calendar),
                contentDescription = null,
                tint = if (enabled) colors.iconSecondary else colors.textDisabled,
                modifier = Modifier.size(CalendarIconSize),
            )
        }
    }
}

private const val PREVIEW_LABEL = "진단 시기"
private const val PREVIEW_PLACEHOLDER = "YY.MM.DD"
private const val PREVIEW_VALUE = "24.01.01"

@ComponentPreviews
@Composable
private fun ItdamDateFieldPreview() {
    ComponentPreviewSurface {
        ItdamDateField(value = null, placeholder = PREVIEW_PLACEHOLDER, onClick = {}, label = PREVIEW_LABEL)
        ItdamDateField(value = PREVIEW_VALUE, placeholder = PREVIEW_PLACEHOLDER, onClick = {})
        ItdamDateField(value = null, placeholder = PREVIEW_PLACEHOLDER, onClick = {}, enabled = false)
    }
}
