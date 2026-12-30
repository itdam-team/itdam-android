package com.itdam.app.designsystem.component

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme

/** Material3 달력의 최소 폭, 날짜 칸 48 × 7과 좌우 여백 12씩 */
private val DatePickerMinWidth = 360.dp

private const val FULL_SCALE = 1f

/**
 * 달력 시트 안의 월 달력, Material3 달력에 디자인 시스템 색을 입힘
 * Material3 달력은 폭이 [DatePickerMinWidth]보다 좁으면 토요일이 잘려, 모자란 만큼 달력 전체를 줄여 그림
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ItdamDatePicker(
    state: DatePickerState,
    modifier: Modifier = Modifier,
) {
    val colors = ItdamTheme.colors
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val scale = (maxWidth / DatePickerMinWidth).coerceAtMost(FULL_SCALE)
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density = density.density * scale, fontScale = density.fontScale)) {
            DatePicker(
                state = state,
                title = null,
                headline = null,
                showModeToggle = false,
                colors =
                    DatePickerDefaults.colors(
                        containerColor = colors.bgSurface,
                        selectedDayContainerColor = colors.bgBrand,
                        selectedDayContentColor = colors.textOnColor,
                        selectedYearContainerColor = colors.bgBrand,
                        selectedYearContentColor = colors.textOnColor,
                        todayDateBorderColor = colors.borderBrand,
                        todayContentColor = colors.textBrand,
                    ),
            )
        }
    }
}

/** 시트 여백을 뺀 폭, 화면 폭 360 휴대폰 */
private val PreviewNarrowWidth = 320.dp

@OptIn(ExperimentalMaterial3Api::class)
@ComponentPreviews
@Composable
private fun ItdamDatePickerPreview() {
    ComponentPreviewSurface {
        ItdamDatePicker(state = rememberDatePickerState(), modifier = Modifier.width(PreviewNarrowWidth))
    }
}
