package com.itdam.app.feature.signup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * 01-03 생년월일 달력 시트, Material3 달력에 디자인 시스템 색을 입힘 (2026-12-14 사용자 결정)
 * 오늘 뒤 날짜는 고를 수 없고, [선택 완료]로 넣으며 [닫기]나 바깥을 누르면 칸은 그대로
 */
@Composable
internal fun BirthDateSheet(
    selectedDate: LocalDate?,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    ItdamBottomSheet(onDismiss = onDismiss, title = TITLE) {
        BirthDateContent(selectedDate = selectedDate, today = today, onSelect = onSelect)
    }
}

// 시트 안쪽 내용, Preview에서도 시트 창 없이 그려 보려고 따로 둠
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDateContent(
    selectedDate: LocalDate?,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    val todayMillis = today.toUtcMillis()
    val selectableDates =
        remember(today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayMillis

                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            }
        }
    val pickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = selectedDate?.toUtcMillis(),
            initialDisplayedMonthMillis = (selectedDate ?: today).toUtcMillis(),
            yearRange = DatePickerDefaults.YearRange.first..today.year,
            selectableDates = selectableDates,
        )
    val colors = ItdamTheme.colors

    // 글자가 커지면 달력이 시트보다 길어져 시트 안을 스크롤
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        DatePicker(
            state = pickerState,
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
        ItdamButton(
            text = SELECT_DONE,
            onClick = { pickerState.selectedDateMillis?.let { onSelect(it.toUtcDate()) } },
            enabled = pickerState.selectedDateMillis != null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// Material3 달력은 날짜를 UTC 자정의 밀리초로 다루므로 같은 기준으로 바꿈
private fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun Long.toUtcDate(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date

private const val TITLE = "생년월일"
private const val SELECT_DONE = "선택 완료"

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_TODAY_YEAR = 2026
private const val PREVIEW_TODAY_MONTH = 12
private const val PREVIEW_TODAY_DAY = 15
private const val PREVIEW_BIRTH_YEAR = 1958
private const val PREVIEW_BIRTH_MONTH = 3
private const val PREVIEW_BIRTH_DAY = 2

@Composable
private fun BirthDatePreviewContent() {
    ItdamTheme {
        Box(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) {
            BirthDateContent(
                selectedDate = LocalDate(PREVIEW_BIRTH_YEAR, PREVIEW_BIRTH_MONTH, PREVIEW_BIRTH_DAY),
                today = LocalDate(PREVIEW_TODAY_YEAR, PREVIEW_TODAY_MONTH, PREVIEW_TODAY_DAY),
                onSelect = {},
            )
        }
    }
}

@Preview
@Composable
private fun BirthDateSheetPreview() {
    BirthDatePreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun BirthDateSheetLargeFontPreview() {
    BirthDatePreviewContent()
}
