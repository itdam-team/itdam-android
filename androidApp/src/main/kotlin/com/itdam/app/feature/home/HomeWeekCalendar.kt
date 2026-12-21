package com.itdam.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.rule.filledFraction
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * 02-01 주간 달력, 일요일부터 7일과 날짜마다 복용 진행도 고리 · 진료 띠 표시
 * 날짜를 누르면 [onDateClick], 좌우로 밀면 손가락을 따라 앞뒤 주가 넘어오고 멈춘 주로 [onMoveWeek] (왼쪽으로 밀면 다음 주)
 * 넘어오는 동안의 앞뒤 주는 진료 띠 · 진행도 없이 날짜만 그리고, 멈춘 뒤 불러온 값을 표시
 */
@Composable
internal fun HomeWeekCalendar(
    weekDates: List<LocalDate>,
    today: LocalDate,
    selectedDate: LocalDate,
    visitDays: Set<LocalDate>,
    progress: Map<LocalDate, DailyMedicationProgress>,
    onDateClick: (LocalDate) -> Unit,
    onMoveWeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val weekStart = weekDates.first()
    // 처음 보인 주를 가운데 쪽으로 두고 쪽 번호와 주를 맞춤
    // 쪽 번호만 저장 · 복원되면 기준 주와 어긋나 저절로 넘어가므로, 둘 다 저장하지 않고 [weekDates]를 기준으로 새로 맞춤
    val anchorWeekStart = remember { weekStart }
    val pagerState = remember { PagerState(currentPage = CENTER_PAGE) { PAGE_COUNT } }
    val currentWeekStart by rememberUpdatedState(weekStart)
    val currentOnMoveWeek by rememberUpdatedState(onMoveWeek)

    // [오늘] 버튼처럼 밖에서 주가 바뀌면 그 주로 넘김
    LaunchedEffect(weekStart) {
        val target = pageOf(weekStart, anchorWeekStart)
        if (pagerState.currentPage != target) pagerState.animateScrollToPage(target)
    }
    // 밀어서 멈춘 주가 지금 주와 다르면 그만큼 옮김
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            val weeks = page - pageOf(currentWeekStart, anchorWeekStart)
            if (weeks != 0) currentOnMoveWeek(weeks)
        }
    }

    HorizontalPager(state = pagerState, modifier = modifier, verticalAlignment = Alignment.Top) { page ->
        val pageWeekStart = anchorWeekStart.plus((page - CENTER_PAGE) * DAYS_IN_WEEK, DateTimeUnit.DAY)
        val isShownWeek = pageWeekStart == weekStart
        WeekRow(
            weekStart = pageWeekStart,
            today = today,
            selectedDate = selectedDate,
            visitDays = if (isShownWeek) visitDays else emptySet(),
            progress = if (isShownWeek) progress else emptyMap(),
            onDateClick = onDateClick,
        )
    }
}

@Composable
private fun WeekRow(
    weekStart: LocalDate,
    today: LocalDate,
    selectedDate: LocalDate,
    visitDays: Set<LocalDate>,
    progress: Map<LocalDate, DailyMedicationProgress>,
    onDateClick: (LocalDate) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        repeat(DAYS_IN_WEEK) { index ->
            val date = weekStart.plus(index, DateTimeUnit.DAY)
            DayCell(
                date = date,
                today = today,
                isSelected = date == selectedDate,
                hasVisit = date in visitDays,
                progress = progress[date],
                isLast = index == DAYS_IN_WEEK - 1,
                onClick = { onDateClick(date) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun pageOf(
    weekStart: LocalDate,
    anchorWeekStart: LocalDate,
): Int = CENTER_PAGE + anchorWeekStart.daysUntil(weekStart) / DAYS_IN_WEEK

@Composable
private fun DayCell(
    date: LocalDate,
    today: LocalDate,
    isSelected: Boolean,
    hasVisit: Boolean,
    progress: DailyMedicationProgress?,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dividerColor = ItdamTheme.colors.borderDefault
    val description = if (hasVisit) "${date.fullDayText()}$VISIT_DESCRIPTION_SUFFIX" else date.fullDayText()

    Column(
        modifier =
            modifier
                .drawBehind {
                    drawDashedVerticalLine(dividerColor, x = 0f)
                    if (isLast) drawDashedVerticalLine(dividerColor, x = size.width - DividerWidth.toPx())
                }.clickable(role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    selected = isSelected
                }.padding(vertical = ItdamTheme.spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = date.dayOfWeekText(),
            style = ItdamTheme.typography.regular12,
            color = ItdamTheme.colors.textTertiary,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(ItdamTheme.spacing.sm))
        DayRing(date = date, today = today, isSelected = isSelected, progress = progress)
        Spacer(modifier = Modifier.height(ItdamTheme.spacing.sm))
        if (hasVisit) VisitBand() else Spacer(modifier = Modifier.height(VisitBandHeight))
    }
}

/**
 * 날짜 숫자와 복용 진행도 고리, 04-01 High fi 고리 모양
 * 지난 날은 실선 고리, 오늘은 파란 고리 · 숫자, 앞으로의 날짜는 점선 고리
 * 고른 날짜는 옅은 파랑 동그라미를 뒤에 깖
 * 글자가 커지면 고리도 칸 폭까지 커지고, 그래도 넘치면 숫자를 고리 안에 맞게 줄임
 */
@Composable
private fun DayRing(
    date: LocalDate,
    today: LocalDate,
    isSelected: Boolean,
    progress: DailyMedicationProgress?,
) {
    val colors = ItdamTheme.colors
    val isToday = date == today
    val isFuture = date > today
    val fraction = progress?.filledFraction ?: 0f
    val trackColor = if (isToday) colors.bgBrand.copy(alpha = TODAY_TRACK_ALPHA) else PastTrackColor
    val fillColor = if (isToday) colors.bgBrand else ItdamPalette.primary400
    val dashedColor = colors.borderDefault
    val futureFill = colors.bgCanvas
    val numberStyle = ItdamTheme.typography.medium16
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val ringSize = minOf(RingSize * fontScale, maxWidth)
        val backgroundSize = minOf(maxOf(SelectedBackgroundSize, ringSize), maxWidth)
        Box(
            modifier =
                Modifier
                    .size(backgroundSize)
                    .then(if (isSelected) Modifier.background(colors.bgBrandSubtle, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(ringSize)
                        .drawBehind {
                            if (isFuture) {
                                drawCircle(futureFill)
                                drawCircle(
                                    color = dashedColor,
                                    radius = size.minDimension / 2 - FutureRingWidth.toPx() / 2,
                                    style = Stroke(width = FutureRingWidth.toPx(), pathEffect = dashEffect()),
                                )
                            } else {
                                drawProgressRing(trackColor = trackColor, fillColor = fillColor, fraction = fraction)
                            }
                        }.padding(RingWidth),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = date.day.toString(),
                    style = numberStyle.copy(color = if (isToday) colors.textBrand else colors.textPrimary),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = MinNumberFontSize, maxFontSize = numberStyle.fontSize),
                )
            }
        }
    }
}

/** 진료가 있는 날의 띠, High fi 병원 이름 자리에 「진료」 */
@Composable
private fun VisitBand() {
    val borderColor = ItdamTheme.colors.borderBrand
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = VisitBandHeight)
                .background(ItdamTheme.colors.bgBrand.copy(alpha = VISIT_BAND_ALPHA))
                .drawBehind {
                    drawRect(color = borderColor, size = Size(VisitBandBorderWidth.toPx(), size.height))
                }.padding(horizontal = ItdamTheme.spacing.sm),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = VISIT_BAND_TEXT,
            style = ItdamTheme.typography.medium10,
            color = ItdamTheme.colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun DrawScope.drawProgressRing(
    trackColor: Color,
    fillColor: Color,
    fraction: Float,
) {
    val stroke = RingWidth.toPx()
    val diameter = size.minDimension - stroke
    val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
    val arcSize = Size(diameter, diameter)
    drawArc(
        trackColor,
        startAngle = 0f,
        sweepAngle = FULL_CIRCLE,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(stroke),
    )
    if (fraction > 0f) {
        drawArc(
            color = fillColor,
            startAngle = RING_START_ANGLE,
            sweepAngle = FULL_CIRCLE * fraction,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawDashedVerticalLine(
    color: Color,
    x: Float,
) {
    drawLine(
        color = color,
        start = Offset(x, 0f),
        end = Offset(x, size.height),
        strokeWidth = DividerWidth.toPx(),
        pathEffect = dashEffect(),
    )
}

private fun DrawScope.dashEffect(): PathEffect = PathEffect.dashPathEffect(floatArrayOf(DashLength.toPx(), DashLength.toPx()))

/** 『11월 9일 (화)』처럼 머리글에 쓰는 날짜 */
internal fun LocalDate.headerText(): String = "${month.ordinal + 1}$MONTH_SUFFIX ${day}$DAY_SUFFIX (${dayOfWeekText()})"

/** 「11월 18일 수요일」처럼 다른 날짜를 볼 때 쓰는 날짜 */
internal fun LocalDate.fullDayText(): String = "${month.ordinal + 1}$MONTH_SUFFIX ${day}$DAY_SUFFIX ${dayOfWeekText()}$WEEKDAY_SUFFIX"

/** 일 ~ 토 한 글자 */
internal fun LocalDate.dayOfWeekText(): String = DAY_OF_WEEK_TEXTS[dayOfWeek.ordinal]

private const val VISIT_BAND_TEXT = "진료"
private const val VISIT_DESCRIPTION_SUFFIX = ", 진료"
private const val MONTH_SUFFIX = "월"
private const val DAY_SUFFIX = "일"
private const val WEEKDAY_SUFFIX = "요일"

// kotlinx-datetime DayOfWeek 순서(월 ~ 일)
private val DAY_OF_WEEK_TEXTS = listOf("월", "화", "수", "목", "금", "토", "일")

// High fi 04-01 고리 32.9 · 선 2.0 ~ 2.2를 토큰 근처 값으로 맞춤
private val RingSize = 32.dp
private val RingWidth = 2.dp
private val FutureRingWidth = 1.dp

// 04-01의 고른 날 동그라미 51.7은 홈 칸 폭 49보다 커서 칸 안에 들어가는 크기로 둠
private val SelectedBackgroundSize = 48.dp

// 글자가 커져 고리에 안 들어갈 때 줄일 수 있는 가장 작은 숫자 크기, 디자인 시스템 가장 작은 글자 10
private val MinNumberFontSize = 10.sp
private const val TODAY_TRACK_ALPHA = 0.3f

// High fi 지난 날 고리 바탕 #ECE7DD는 변수에 없어 가까운 gray200을 씀
private val PastTrackColor = ItdamPalette.gray200
private const val FULL_CIRCLE = 360f

// 12시 방향부터 시계 방향으로 채움
private const val RING_START_ANGLE = -90f
private val DividerWidth = 1.dp
private val DashLength = 2.dp
private val VisitBandHeight = 16.dp
private val VisitBandBorderWidth = 2.dp

// High fi 다섯 장 가운데 네 장의 옅은 파랑
private const val VISIT_BAND_ALPHA = 0.1f

// 주간 달력 쪽 수, 처음 주에서 앞뒤로 약 20년씩 넘길 수 있는 넉넉한 값
private const val PAGE_COUNT = 2001
private const val CENTER_PAGE = PAGE_COUNT / 2

private val PreviewToday = LocalDate(2026, 11, 18)
private const val PREVIEW_PLANNED = 4
private const val PREVIEW_VISIT_DAYS_LATER = 2

@ComponentPreviews
@Composable
private fun HomeWeekCalendarPreview() {
    val weekStart = weekStartOf(PreviewToday)
    val dates = (0 until DAYS_IN_WEEK).map { weekStart.plus(it, DateTimeUnit.DAY) }
    ComponentPreviewSurface {
        HomeWeekCalendar(
            weekDates = dates,
            today = PreviewToday,
            selectedDate = PreviewToday,
            visitDays = setOf(PreviewToday.plus(PREVIEW_VISIT_DAYS_LATER, DateTimeUnit.DAY)),
            // 지난 날은 날마다 하나씩 더 체크한 가상 진행도
            progress =
                dates.withIndex().associate { (index, date) ->
                    date to DailyMedicationProgress(date, plannedCount = PREVIEW_PLANNED, checkedCount = index)
                },
            onDateClick = {},
            onMoveWeek = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
