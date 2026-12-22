package com.itdam.app.feature.visit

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
 * 03-02 방문일 · 03-09 다음 예약 날짜 달력 시트, 01-03 생년월일 달력과 같은 모양
 * [allowsPast]가 거짓이면 오늘보다 과거 날짜는 고를 수 없고, [선택 완료]로 넣으며 [닫기]나 바깥을 누르면 칸은 그대로
 * 지난 날도 고르는 04-05 먹기 시작한 날은 [allowsPast]를 참으로 둠
 */
@Composable
internal fun VisitDateSheet(
    selectedDate: LocalDate?,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    title: String = VISIT_DATE_TITLE,
    allowsPast: Boolean = false,
) {
    ItdamBottomSheet(onDismiss = onDismiss, title = title) {
        VisitDateContent(selectedDate = selectedDate, today = today, allowsPast = allowsPast, onSelect = onSelect)
    }
}

// 시트 안쪽 내용, Preview에서도 시트 창 없이 그려 보려고 따로 둠
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitDateContent(
    selectedDate: LocalDate?,
    today: LocalDate,
    allowsPast: Boolean,
    onSelect: (LocalDate) -> Unit,
) {
    val todayMillis = today.toUtcMillis()
    val selectableDates =
        remember(today, allowsPast) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = allowsPast || utcTimeMillis >= todayMillis

                override fun isSelectableYear(year: Int): Boolean = allowsPast || year >= today.year
            }
        }
    val pickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = selectedDate?.toUtcMillis(),
            initialDisplayedMonthMillis = (selectedDate ?: today).toUtcMillis(),
            yearRange = (if (allowsPast) DatePickerDefaults.YearRange.first else today.year)..DatePickerDefaults.YearRange.last,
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

private const val VISIT_DATE_TITLE = "방문일"
private const val SELECT_DONE = "선택 완료"

private const val LARGE_FONT_SCALE = 2f
private val previewToday = LocalDate(year = 2026, month = 11, day = 20)
private val previewSelected = LocalDate(year = 2026, month = 11, day = 22)

@Composable
private fun VisitDatePreviewContent() {
    ItdamTheme {
        Box(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) {
            VisitDateContent(selectedDate = previewSelected, today = previewToday, allowsPast = false, onSelect = {})
        }
    }
}

@Preview
@Composable
private fun VisitDateSheetPreview() {
    VisitDatePreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun VisitDateSheetLargeFontPreview() {
    VisitDatePreviewContent()
}
