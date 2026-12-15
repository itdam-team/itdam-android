package com.itdam.app.feature.questionnaire

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.RecordPeriod

/**
 * 01-11 연도 고르기 시트를 여는 시기 칸, 고른 시기나 [placeholder]와 오른쪽 "고르기 ∨" 표시
 * 01-06 · 01-08 · 01-09 · 01-10 모두 이 모양으로 맞춤 (2026-12-14 사용자 결정)
 */
@Composable
internal fun PeriodField(
    period: RecordPeriod?,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)
    // ItdamTextField의 상자와 같은 모양으로 그림
    Row(
        modifier =
            modifier
                .heightIn(min = MinTouchSize)
                .clip(shape)
                .background(colors.bgSurface, shape)
                .border(BorderWidth, colors.borderStrong, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        Text(
            text = period?.displayText ?: placeholder,
            style = ItdamTheme.typography.regular16,
            color = if (period == null) colors.textTertiary else colors.textPrimary,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
        )
        Text(text = PICK_HINT, style = ItdamTheme.typography.regular14, color = colors.textSecondary)
    }
}

private const val PICK_HINT = "고르기 ∨"

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_PLACEHOLDER = "수술 연도"
private const val PREVIEW_YEAR = 2024

@Composable
private fun PeriodFieldPreviewContent() {
    ItdamTheme {
        Column(
            modifier =
                Modifier
                    .background(ItdamTheme.colors.bgSurface)
                    .padding(ItdamTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            PeriodField(period = null, placeholder = PREVIEW_PLACEHOLDER, onClick = {}, modifier = Modifier.fillMaxWidth())
            PeriodField(
                period = RecordPeriod.Year(PREVIEW_YEAR),
                placeholder = PREVIEW_PLACEHOLDER,
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
            )
            PeriodField(
                period = RecordPeriod.FiveToTenYears,
                placeholder = PREVIEW_PLACEHOLDER,
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview
@Composable
private fun PeriodFieldPreview() {
    PeriodFieldPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun PeriodFieldLargeFontPreview() {
    PeriodFieldPreviewContent()
}
