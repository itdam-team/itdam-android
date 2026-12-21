package com.itdam.app.feature.visit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.rule.visitTimeSlots
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.number

/** 시간 칩, 오전 · 오후로 나눠 한 줄에 네 개씩, 03-02 방문 시간과 03-09 다음 예약에서 씀 (High fi 03-02) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VisitTimeChips(
    selectedTime: LocalTime?,
    onSelect: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (morning, afternoon) = visitTimeSlots.partition { it.hour < NOON_HOUR }
    // High fi 오전 · 오후 묶음 사이 35를 디자인 시스템 xl로 맞춤
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl)) {
        listOf(AM_TEXT to morning, PM_TEXT to afternoon).forEach { (period, slots) ->
            Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
                Text(text = period, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
                FlowRow(
                    maxItemsInEachRow = TIME_CHIPS_PER_ROW,
                    horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
                ) {
                    slots.forEach { time ->
                        ItdamChip(
                            text = time.toChipText(),
                            selected = time == selectedTime,
                            role = Role.RadioButton,
                            onClick = { onSelect(time) },
                            modifier = Modifier.widthIn(min = TimeChipMinWidth),
                        )
                    }
                }
            }
        }
    }
}

/** 날짜 칸에 고른 날짜를 보여 주는 High fi 채운 화면의 "2026.12.24" 형식, 월 · 일은 두 자리로 채움 */
internal fun LocalDate.visitDateFieldText(): String = "$year$DATE_SEPARATOR${month.number.toTwoDigits()}$DATE_SEPARATOR${day.toTwoDigits()}"

/** 시각 칸에 고른 시각을 보여 주는 High fi 채운 화면의 "오전 9:00" 형식, 낮 12시부터는 오후 */
internal fun LocalTime.visitTimeFieldText(): String {
    val period = if (hour < NOON_HOUR) AM_TEXT else PM_TEXT
    val hour12 = (hour % NOON_HOUR).let { if (it == 0) NOON_HOUR else it }
    return "$period $hour12$TIME_SEPARATOR${minute.toTwoDigits()}"
}

// High fi 칩의 "8:00" · "13:30" 형식
private fun LocalTime.toChipText(): String = "$hour$TIME_SEPARATOR${minute.toTwoDigits()}"

private fun Int.toTwoDigits(): String = toString().padStart(TWO_DIGITS, ZERO_PAD)

/** 고르기 전 날짜 칸 · 시각 칸의 안내 글 */
internal const val VISIT_DATE_PLACEHOLDER = "YY.MM.DD"
internal const val VISIT_TIME_PLACEHOLDER = "00:00"

private const val AM_TEXT = "오전"
private const val PM_TEXT = "오후"
private const val NOON_HOUR = 12
private const val TIME_CHIPS_PER_ROW = 4
private const val DATE_SEPARATOR = "."
private const val TIME_SEPARATOR = ":"
private const val TWO_DIGITS = 2
private const val ZERO_PAD = '0'

/** 시간 칩 최소 폭, High fi 66, 글자가 커지면 넓어짐 */
private val TimeChipMinWidth = 66.dp

private val PreviewTime = LocalTime(hour = 9, minute = 0)

@ComponentPreviews
@Composable
private fun VisitTimeChipsPreview() {
    ComponentPreviewSurface { VisitTimeChips(selectedTime = PreviewTime, onSelect = {}) }
}
