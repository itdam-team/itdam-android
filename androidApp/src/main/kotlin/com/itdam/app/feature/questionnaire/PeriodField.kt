package com.itdam.app.feature.questionnaire

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamDateField
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.RecordPeriod

/**
 * 01-11 연도 고르기 시트를 여는 시기 칸, 고른 시기나 [placeholder]와 오른쪽 달력 아이콘 표시
 * 01-06 · 01-08 · 01-09 · 01-10 모두 이 모양으로 맞춤 (2026-12-14 사용자 결정)
 * 고르는 방법은 화면정의서대로 연도 · 대략 시기 시트이고 모양만 High fi 날짜 칸을 따름 (2026-12-16 사용자 결정)
 */
@Composable
internal fun PeriodField(
    period: RecordPeriod?,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    ItdamDateField(
        value = period?.displayText,
        placeholder = placeholder,
        onClick = onClick,
        label = label,
        modifier = modifier,
    )
}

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
