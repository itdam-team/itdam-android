package com.itdam.app.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import com.itdam.app.domain.rule.VisitCardAction
import com.itdam.app.domain.rule.VisitHeadline
import com.itdam.app.domain.rule.actions
import com.itdam.app.domain.rule.daysLeft
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * 02-01 진료 구역, 가장 가까운 진료 기준 제목 · [전체 일정 보기] · 진료마다 카드 한 장의 캐러셀
 * 예정된 진료가 없으면 [진료 일정 추가하기] 카드 하나만 표시
 */
@Composable
internal fun HomeVisitSection(
    headline: VisitHeadline,
    cards: List<VisitCard>,
    today: LocalDate,
    onViewAll: () -> Unit,
    onCardAction: (VisitCardAction) -> Unit,
    onAddVisit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    Column(modifier = modifier.fillMaxWidth()) {
        HomeSectionHeader(
            title = headline.text(),
            linkText = VIEW_ALL_VISITS_TEXT,
            onLinkClick = onViewAll,
            modifier = Modifier.padding(horizontal = spacing.xl),
        )
        Spacer(modifier = Modifier.height(spacing.lg))
        if (cards.isEmpty()) {
            NoVisitCard(onAddVisit = onAddVisit, modifier = Modifier.padding(horizontal = spacing.xl))
            return@Column
        }
        val pagerState = rememberPagerState { cards.size }
        // 카드 사이 12, 오른쪽에 다음 카드가 조금 보이도록 좌우 여백만큼 비움
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = spacing.xl),
            pageSpacing = spacing.md,
            verticalAlignment = Alignment.Top,
        ) { page ->
            VisitCardItem(card = cards[page], today = today, onAction = onCardAction)
        }
        // 카드가 한 장이면 넘길 쪽이 없어 점을 숨김
        if (cards.size > 1) {
            Spacer(modifier = Modifier.height(spacing.lg))
            PageDots(count = cards.size, current = pagerState.currentPage, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

/** 진료 카드 한 장, 남은 날 칩 · 병원 · 날짜와 시각 · 의사 그림 · 상태에 따른 버튼 */
@Composable
private fun VisitCardItem(
    card: VisitCard,
    today: LocalDate,
    onAction: (VisitCardAction) -> Unit,
) {
    val spacing = ItdamTheme.spacing
    val shape = RoundedCornerShape(ItdamTheme.radius.xxl)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .homeShadow(shape)
                .background(ItdamTheme.colors.bgSurface, shape)
                .padding(spacing.xl),
    ) {
        Row {
            Column(modifier = Modifier.weight(1f)) {
                DaysLeftChip(daysLeft = card.daysLeft(today))
                Spacer(modifier = Modifier.height(spacing.sm))
                Text(text = card.hospitalName, style = ItdamTheme.typography.semiBold24, color = ItdamTheme.colors.textPrimary)
                Spacer(modifier = Modifier.height(spacing.xs))
                Text(
                    text = card.visitDateTimeText(),
                    style = ItdamTheme.typography.semiBold16,
                    color = ItdamTheme.colors.textTertiary,
                )
            }
            // 장식 그림이라 읽어 주지 않음
            Image(
                painter = painterResource(R.drawable.img_doctor_card),
                contentDescription = null,
                modifier = Modifier.size(width = DoctorWidth, height = DoctorHeight),
            )
        }
        Spacer(modifier = Modifier.height(spacing.xl))
        VisitCardButtons(actions = card.actions, onAction = onAction)
    }
}

/** 『D-Day』 · 『D-n』 칩, 남은 날은 칩으로만 표시 */
@Composable
private fun DaysLeftChip(daysLeft: Int) {
    Box(
        modifier =
            Modifier
                .heightIn(min = ChipHeight)
                .background(ItdamTheme.colors.bgBrandSubtle, CircleShape)
                .padding(horizontal = ItdamTheme.spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (daysLeft == 0) D_DAY_TEXT else "$D_PREFIX$daysLeft",
            style = ItdamTheme.typography.medium12,
            color = ItdamTheme.colors.textBrand,
        )
    }
}

/** 버튼 하나는 검정 가득, 두 개는 왼쪽 검정 [메모 추가]와 오른쪽 파랑 */
@Composable
private fun VisitCardButtons(
    actions: List<VisitCardAction>,
    onAction: (VisitCardAction) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        actions.forEachIndexed { index, action ->
            val isPrimary = actions.size > 1 && index == actions.lastIndex
            HomeCardButton(
                text = action.text(),
                containerColor = if (isPrimary) ItdamTheme.colors.bgBrand else ItdamTheme.colors.bgInverse,
                onClick = { onAction(action) },
                modifier =
                    Modifier.weight(
                        if (actions.size == 1) {
                            1f
                        } else if (isPrimary) {
                            PRIMARY_BUTTON_WEIGHT
                        } else {
                            SIDE_BUTTON_WEIGHT
                        },
                    ),
            )
        }
    }
}

/** 홈 카드 안의 꽉 찬 버튼, 흰 글자와 왼쪽 아이콘(있으면) */
@Composable
internal fun HomeCardButton(
    text: String,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Row(
        modifier =
            modifier
                .heightIn(min = MinTouchSize)
                .background(containerColor, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = ItdamTheme.colors.iconOnColor,
                modifier = Modifier.size(AddVisitIconSize),
            )
        }
        Text(
            text = text,
            style = if (iconRes == null) ItdamTheme.typography.medium14 else ItdamTheme.typography.semiBold14,
            color = ItdamTheme.colors.textOnColor,
            textAlign = TextAlign.Center,
        )
    }
}

/** 예정된 진료가 없을 때의 카드, 달력 아이콘과 [진료 일정 추가하기] → 03-02 */
@Composable
private fun NoVisitCard(
    onAddVisit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.xxl)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .homeShadow(shape)
                .background(ItdamTheme.colors.bgSurface, shape)
                .padding(ItdamTheme.spacing.xl),
    ) {
        HomeCardButton(
            text = ADD_VISIT_TEXT,
            containerColor = ItdamTheme.colors.bgInverse,
            onClick = onAddVisit,
            iconRes = R.drawable.ic_calendar_outline,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 지금 보는 카드의 쪽 위치, 지금 쪽은 길쭉한 파랑 */
@Composable
private fun PageDots(
    count: Int,
    current: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        repeat(count) { index ->
            val isCurrent = index == current
            Box(
                modifier =
                    Modifier
                        .size(width = if (isCurrent) ActiveDotWidth else DotSize, height = DotSize)
                        .background(if (isCurrent) ItdamTheme.colors.bgBrand else ItdamTheme.colors.borderDefault, CircleShape),
            )
        }
    }
}

private fun VisitHeadline.text(): String =
    when (this) {
        is VisitHeadline.DaysLeft -> "$DAYS_LEFT_PREFIX$days$DAYS_LEFT_SUFFIX"
        VisitHeadline.Today -> TODAY_VISIT_TEXT
        VisitHeadline.NoVisit -> NO_VISIT_TEXT
    }

private fun VisitCardAction.text(): String =
    when (this) {
        VisitCardAction.WRITE_PREP_MEMO -> WRITE_PREP_MEMO_TEXT
        VisitCardAction.ADD_MEMO -> ADD_MEMO_TEXT
        VisitCardAction.START_VISIT -> START_VISIT_TEXT
        VisitCardAction.WRITE_SUMMARY -> WRITE_SUMMARY_TEXT
        VisitCardAction.VIEW_SUMMARY -> VIEW_SUMMARY_TEXT
    }

/** 「11월 22일 일요일 · 오후 2시」, 분이 있으면 「오후 2시 30분」, 시각이 없으면 「11월 22일 일요일」 */
private fun VisitCard.visitDateTimeText(): String {
    val time = time ?: return date.fullDayText()
    val hour12 = (time.hour % HALF_DAY_HOURS).let { if (it == 0) HALF_DAY_HOURS else it }
    val period = if (time.hour < HALF_DAY_HOURS) AM_TEXT else PM_TEXT
    val minuteText = if (time.minute == 0) "" else " ${time.minute}$MINUTE_SUFFIX"
    return "${date.fullDayText()}$DATE_TIME_SEPARATOR$period $hour12$HOUR_SUFFIX$minuteText"
}

private const val VIEW_ALL_VISITS_TEXT = "전체 일정 보기"
private const val DAYS_LEFT_PREFIX = "다음 진료까지 "
private const val DAYS_LEFT_SUFFIX = "일 남았어요"
private const val TODAY_VISIT_TEXT = "오늘 진료가 있어요"
private const val NO_VISIT_TEXT = "예정된 진료가 없어요"
private const val ADD_VISIT_TEXT = "진료 일정 추가하기"
private const val WRITE_PREP_MEMO_TEXT = "진료 준비 메모 작성"
private const val ADD_MEMO_TEXT = "메모 추가"
private const val START_VISIT_TEXT = "진료 시작"
private const val WRITE_SUMMARY_TEXT = "진료 요약 작성"
private const val VIEW_SUMMARY_TEXT = "진료 요약 보기"
private const val D_DAY_TEXT = "D-Day"
private const val D_PREFIX = "D-"
private const val AM_TEXT = "오전"
private const val PM_TEXT = "오후"
private const val HOUR_SUFFIX = "시"
private const val MINUTE_SUFFIX = "분"
private const val DATE_TIME_SEPARATOR = " · "
private const val HALF_DAY_HOURS = 12

// High fi 두 버튼 폭 102 : 208
private const val SIDE_BUTTON_WEIGHT = 102f
private const val PRIMARY_BUTTON_WEIGHT = 208f

// High fi 의사 그림 99.9 x 91.2
private val DoctorWidth = 100.dp
private val DoctorHeight = 91.dp
private val ChipHeight = 17.dp
private val AddVisitIconSize = 20.dp

// High fi 지금 쪽 점 15.25 x 6을 반올림
private val ActiveDotWidth = 16.dp
private val DotSize = 6.dp

private val PreviewToday = LocalDate(2026, 11, 20)
private val PreviewTime = LocalTime(hour = 14, minute = 0)

private fun previewCard(
    status: VisitCardStatus,
    date: LocalDate = PreviewToday,
) = VisitCard(id = status.name, date = date, time = PreviewTime, hospitalName = "예시내과", status = status)

@ComponentPreviews
@Composable
private fun HomeVisitSectionPreview() {
    ComponentPreviewSurface {
        // 홈에는 지난 진료가 오지 않아 진료 완료 상태는 그리지 않음
        VisitCardStatus.entries.filterNot { it == VisitCardStatus.COMPLETED }.forEach { status ->
            VisitCardItem(card = previewCard(status), today = PreviewToday, onAction = {})
        }
        HomeVisitSection(
            headline = VisitHeadline.NoVisit,
            cards = emptyList(),
            today = PreviewToday,
            onViewAll = {},
            onCardAction = {},
            onAddVisit = {},
        )
    }
}
