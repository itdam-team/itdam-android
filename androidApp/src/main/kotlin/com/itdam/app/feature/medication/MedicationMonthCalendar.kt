package com.itdam.app.feature.medication

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.rule.monthWeeksOf
import com.itdam.app.feature.home.dayOfWeekText
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.yearMonth

/**
 * 04-01 월간 달력, 제목 양옆의 ‹ ›로 앞뒤 달을 넘기고 날짜마다 주간 띠와 같은 고리 · 진료 띠 표시
 * 첫 줄과 마지막 줄의 앞뒤 달 날짜는 흐리게 그림
 */
@Composable
internal fun MedicationMonthCalendar(
    month: YearMonth,
    weeks: List<List<LocalDate>>,
    today: LocalDate,
    selectedDate: LocalDate,
    visitDays: Set<LocalDate>,
    progress: Map<LocalDate, DailyMedicationProgress>,
    onDateClick: (LocalDate) -> Unit,
    onMoveMonth: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        MonthTitle(month = month, onMoveMonth = onMoveMonth)
        Row(modifier = Modifier.fillMaxWidth().padding(top = ItdamTheme.spacing.xs, bottom = ItdamTheme.spacing.xs)) {
            weeks.first().forEach { date ->
                Text(
                    text = date.dayOfWeekText(),
                    style = ItdamTheme.typography.regular12,
                    color = ItdamTheme.colors.textTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    // 날짜마다 요일까지 읽어 주므로 따로 읽지 않음
                    modifier = Modifier.weight(1f).clearAndSetSemantics {},
                )
            }
        }
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    MonthDayCell(
                        date = date,
                        today = today,
                        isSelected = date == selectedDate,
                        hasVisit = date in visitDays,
                        progress = progress[date],
                        isOtherMonth = date.yearMonth != month,
                        onClick = { onDateClick(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** ‹ 2026년 11월 › */
@Composable
private fun MonthTitle(
    month: YearMonth,
    onMoveMonth: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MoveButton(description = PREVIOUS_MONTH_DESCRIPTION, rotation = HALF_TURN, onClick = { onMoveMonth(-1) })
        Text(
            text = "${month.year}$YEAR_SUFFIX ${month.month.number}$MONTH_SUFFIX",
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false),
        )
        MoveButton(description = NEXT_MONTH_DESCRIPTION, rotation = 0f, onClick = { onMoveMonth(1) })
    }
}

@Composable
private fun MoveButton(
    description: String,
    rotation: Float,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier.size(MinTouchSize).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = description,
            tint = ItdamTheme.colors.iconDefault,
            modifier = Modifier.size(MoveIconSize).rotate(rotation),
        )
    }
}

private const val PREVIOUS_MONTH_DESCRIPTION = "이전 달"
private const val NEXT_MONTH_DESCRIPTION = "다음 달"
private const val YEAR_SUFFIX = "년"
private const val MONTH_SUFFIX = "월"
private const val HALF_TURN = 180f
private val MoveIconSize = 24.dp

private val PreviewToday = LocalDate(2026, 11, 9)
private const val PREVIEW_PLANNED = 6

@ComponentPreviews
@Composable
private fun MedicationMonthCalendarPreview() {
    val month = PreviewToday.yearMonth
    val weeks = monthWeeksOf(month)
    ComponentPreviewSurface {
        MedicationMonthCalendar(
            month = month,
            weeks = weeks,
            today = PreviewToday,
            selectedDate = LocalDate(2026, 11, 4),
            visitDays = setOf(LocalDate(2026, 11, 18)),
            progress =
                weeks.flatten().associateWith { date ->
                    DailyMedicationProgress(date, plannedCount = PREVIEW_PLANNED, checkedCount = date.day % PREVIEW_PLANNED)
                },
            onDateClick = {},
            onMoveMonth = {},
        )
    }
}
