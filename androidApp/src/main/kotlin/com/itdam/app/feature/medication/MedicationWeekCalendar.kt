package com.itdam.app.feature.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.rule.DAYS_IN_WEEK
import com.itdam.app.domain.rule.filledFraction
import com.itdam.app.domain.rule.hasPlannedMedication
import com.itdam.app.domain.rule.weekDatesOf
import com.itdam.app.domain.rule.weekStartOf
import com.itdam.app.feature.home.dayOfWeekText
import com.itdam.app.feature.home.fullDayText
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * 02-01 홈 · 04-01 복약 기록의 주간 달력, 일요일부터 7일과 날짜마다 복용 진행도 고리 · 진료 띠 표시
 * 날짜를 누르면 [onDateClick], 좌우로 밀면 손가락을 따라 앞뒤 주가 넘어오고 멈춘 주로 [onMoveWeek] (왼쪽으로 밀면 다음 주)
 * [showDividers]면 날짜 칸 사이에 점선을 그림
 * 넘어오는 동안의 앞뒤 주는 진료 띠 · 진행도 없이 날짜만 그리고, 멈춘 뒤 불러온 값을 표시
 */
@Composable
internal fun MedicationWeekCalendar(
    weekDates: List<LocalDate>,
    today: LocalDate,
    selectedDate: LocalDate,
    visitDays: Set<LocalDate>,
    progress: Map<LocalDate, DailyMedicationProgress>,
    onDateClick: (LocalDate) -> Unit,
    onMoveWeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showDividers: Boolean = true,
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

    HorizontalPager(state = pagerState, modifier = modifier.skipZeroWidth(), verticalAlignment = Alignment.Top) { page ->
        val pageWeekStart = anchorWeekStart.plus((page - CENTER_PAGE) * DAYS_IN_WEEK, DateTimeUnit.DAY)
        val isShownWeek = pageWeekStart == weekStart
        WeekRow(
            weekStart = pageWeekStart,
            today = today,
            selectedDate = selectedDate,
            visitDays = if (isShownWeek) visitDays else emptySet(),
            progress = if (isShownWeek) progress else emptyMap(),
            onDateClick = onDateClick,
            showDividers = showDividers,
        )
    }
}

/**
 * 폭이 0이면 안쪽을 재지 않고 비워 둠, 화면이 다시 만들어지는 순간 폭이 0으로 들어올 때가 있음
 * 쪽의 폭도 0이 되면 아무리 놓아도 화면이 차지 않아, 달력이 남은 쪽을 모두 만들다 멈추는 것을 막음
 */
private fun Modifier.skipZeroWidth(): Modifier =
    layout { measurable, constraints ->
        if (constraints.maxWidth == 0) return@layout layout(width = 0, height = constraints.minHeight) {}
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(x = 0, y = 0) }
    }

@Composable
private fun WeekRow(
    weekStart: LocalDate,
    today: LocalDate,
    selectedDate: LocalDate,
    visitDays: Set<LocalDate>,
    progress: Map<LocalDate, DailyMedicationProgress>,
    onDateClick: (LocalDate) -> Unit,
    showDividers: Boolean,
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
                showDividers = showDividers,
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
    showDividers: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dividerColor = ItdamTheme.colors.borderDefault
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            modifier
                .drawBehind {
                    if (showDividers) drawDashedVerticalLine(dividerColor, x = 0f)
                    if (showDividers && isLast) drawDashedVerticalLine(dividerColor, x = size.width - DividerWidth.toPx())
                }.clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
                .daySemantics(date = date, hasVisit = hasVisit, isSelected = isSelected)
                .padding(vertical = ItdamTheme.spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = date.dayOfWeekText(),
            style = ItdamTheme.typography.regular12,
            color = ItdamTheme.colors.textTertiary,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(ItdamTheme.spacing.sm))
        DayRing(
            date = date,
            today = today,
            isSelected = isSelected,
            progress = progress,
            pressInteractionSource = interactionSource,
        )
        Spacer(modifier = Modifier.height(ItdamTheme.spacing.sm))
        if (hasVisit) VisitBand() else Spacer(modifier = Modifier.height(VisitBandHeight))
    }
}

/** 월간 달력의 날짜 한 칸, 진료가 있는 날만 아래에 띠를 두고 [isOtherMonth]면 흐리게 표시 */
@Composable
internal fun MonthDayCell(
    date: LocalDate,
    today: LocalDate,
    isSelected: Boolean,
    hasVisit: Boolean,
    progress: DailyMedicationProgress?,
    isOtherMonth: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            modifier
                .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
                .daySemantics(date = date, hasVisit = hasVisit, isSelected = isSelected)
                .alpha(if (isOtherMonth) OTHER_MONTH_ALPHA else 1f)
                .heightIn(min = MonthCellMinHeight)
                .padding(vertical = ItdamTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs),
    ) {
        DayRing(
            date = date,
            today = today,
            isSelected = isSelected,
            progress = progress,
            pressInteractionSource = interactionSource,
        )
        if (hasVisit) VisitBand()
    }
}

/** 날짜 칸을 「11월 18일 수요일, 진료」처럼 한 번에 읽어 줌 */
private fun Modifier.daySemantics(
    date: LocalDate,
    hasVisit: Boolean,
    isSelected: Boolean,
): Modifier =
    semantics(mergeDescendants = true) {
        contentDescription = if (hasVisit) "${date.fullDayText()}$VISIT_DESCRIPTION_SUFFIX" else date.fullDayText()
        selected = isSelected
    }

/**
 * 날짜 숫자와 복용 진행도 고리, 04-01 High fi 고리 모양
 * 지난 날은 실선 고리, 오늘은 파란 고리 · 숫자, 앞으로의 날짜는 점선 고리, 먹을 약이 없는 날은 고리 없이 숫자만
 * 고른 날짜는 옅은 파랑 동그라미를 뒤에 깖, 날짜 칸 어디를 눌러도 눌림은 [pressInteractionSource]로 이 동그라미 자리에만 표시
 * 글자가 커지면 고리도 칸 폭까지 커지고, 그래도 넘치면 숫자를 고리 안에 맞게 줄임
 */
@Composable
private fun DayRing(
    date: LocalDate,
    today: LocalDate,
    isSelected: Boolean,
    progress: DailyMedicationProgress?,
    pressInteractionSource: InteractionSource,
) {
    val colors = ItdamTheme.colors
    val isToday = date == today
    val isFuture = date > today
    // 아직 불러오지 않은 날은 빈 고리로 두고, 먹을 약이 없다고 확인된 날만 고리를 뺌
    val hasRing = progress?.hasPlannedMedication ?: true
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
                    .clip(CircleShape)
                    .indication(interactionSource = pressInteractionSource, indication = ripple())
                    .then(if (isSelected) Modifier.background(colors.bgBrandSubtle, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(ringSize)
                        .drawBehind {
                            if (!hasRing) return@drawBehind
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

/**
 * 진료가 있는 날의 띠, High fi 병원 이름 자리에 「진료」
 * 칸이 좁아 글자가 넘치면 좌우 여백을 sm에서 xs로 줄이고, 그래도 넘치면 고리 안 숫자처럼 글자를 띠에 맞게 줄임
 */
@Composable
private fun VisitBand() {
    val borderColor = ItdamTheme.colors.borderBrand
    val textStyle = ItdamTheme.typography.medium10.copy(color = ItdamTheme.colors.textTertiary)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = VisitBandHeight)
                .background(ItdamTheme.colors.bgBrand.copy(alpha = VISIT_BAND_ALPHA))
                .drawBehind {
                    drawRect(color = borderColor, size = Size(VisitBandBorderWidth.toPx(), size.height))
                },
        contentAlignment = Alignment.CenterStart,
    ) {
        val textWidth =
            with(density) {
                textMeasurer
                    .measure(VISIT_BAND_TEXT, textStyle)
                    .size.width
                    .toDp()
            }
        val roomyPadding = ItdamTheme.spacing.sm
        val padding = if (textWidth + roomyPadding * 2 <= maxWidth) roomyPadding else ItdamTheme.spacing.xs
        BasicText(
            text = VISIT_BAND_TEXT,
            style = textStyle,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = MinVisitBandFontSize, maxFontSize = textStyle.fontSize),
            modifier = Modifier.padding(horizontal = padding),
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

private const val VISIT_BAND_TEXT = "진료"
private const val VISIT_DESCRIPTION_SUFFIX = ", 진료"

// High fi 04-01 고리 32.9 · 선 2.0 ~ 2.2를 토큰 근처 값으로 맞춤
private val RingSize = 32.dp
private val RingWidth = 2.dp
private val FutureRingWidth = 1.dp

// 04-01의 고른 날 동그라미 51.7은 홈 칸 폭 49보다 커서 칸 안에 들어가는 크기로 둠
private val SelectedBackgroundSize = 48.dp

// 글자가 커져 고리에 안 들어갈 때 줄일 수 있는 가장 작은 숫자 크기, 디자인 시스템 가장 작은 글자 10
private val MinNumberFontSize = 10.sp
private const val TODAY_TRACK_ALPHA = 0.3f

// High fi 월간 달력의 앞뒤 달 날짜 투명도, 줄 사이 거리 59.7을 줄마다 위아래 여백을 더한 56으로 맞춤
private const val OTHER_MONTH_ALPHA = 0.6f
private val MonthCellMinHeight = 56.dp

// High fi 지난 날 고리 바탕 #ECE7DD는 변수에 없어 가까운 gray200을 씀
private val PastTrackColor = ItdamPalette.gray200
private const val FULL_CIRCLE = 360f

// 12시 방향부터 시계 방향으로 채움
private const val RING_START_ANGLE = -90f
private val DividerWidth = 1.dp
private val DashLength = 2.dp
private val VisitBandHeight = 16.dp
private val VisitBandBorderWidth = 2.dp

// 띠에 맞게 줄일 수 있는 가장 작은 글자, 폭 320dp · 글자 2배의 가장 좁은 칸에서도 「진료」가 들어감
private val MinVisitBandFontSize = 6.sp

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
private fun MedicationWeekCalendarPreview() {
    val weekStart = weekStartOf(PreviewToday)
    val dates = weekDatesOf(weekStart)
    ComponentPreviewSurface {
        MedicationWeekCalendar(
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
