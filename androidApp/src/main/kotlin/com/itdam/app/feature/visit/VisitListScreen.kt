package com.itdam.app.feature.visit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.R
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamFabButton
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import com.itdam.app.domain.rule.VisitCardAction
import com.itdam.app.domain.rule.VisitListTab
import com.itdam.app.domain.rule.actions
import com.itdam.app.domain.rule.daysLeft
import com.itdam.app.domain.rule.isPast
import com.itdam.app.feature.home.homeShadow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.koin.compose.viewmodel.koinViewModel

/**
 * 03-01 진료 전체보기, 다가오는 진료와 지난 진료를 카드로 보여 줌
 * 다가오는 진료 카드는 홈 진료 카드와 같은 상태별 버튼과 [일정 변경], 지난 진료 카드는 [진료 요약 작성] · [진료 요약 보기] 하나
 */
@Composable
internal fun VisitListScreen(
    onAddSchedule: () -> Unit,
    onEditSchedule: (visitId: String) -> Unit,
    onVisitAction: (VisitCard, VisitCardAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VisitListViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    // 다른 화면에서 일정을 바꾸고 돌아오면 다시 불러옴
    LifecycleResumeEffect(viewModel) {
        viewModel.load()
        onPauseOrDispose {}
    }
    VisitListScreen(
        uiState = uiState,
        actions =
            VisitListActions(
                onBack = onBack,
                onAddSchedule = onAddSchedule,
                onEditSchedule = onEditSchedule,
                onVisitAction = onVisitAction,
                onRetry = viewModel::load,
            ),
        modifier = modifier,
    )
}

/** 03-01 화면에서 사용자가 누르는 일 묶음 */
private class VisitListActions(
    val onBack: () -> Unit,
    val onAddSchedule: () -> Unit,
    val onEditSchedule: (String) -> Unit,
    val onVisitAction: (VisitCard, VisitCardAction) -> Unit,
    val onRetry: () -> Unit,
)

@Composable
private fun VisitListScreen(
    uiState: VisitListUiState,
    actions: VisitListActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgCanvas,
        topBar = { ItdamTopBar(title = TITLE, onBack = actions.onBack) },
        floatingActionButton = {
            ItdamFabButton(description = ADD_SCHEDULE_DESCRIPTION, onClick = actions.onAddSchedule, size = AddButtonSize)
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when {
            uiState.isLoading -> {
                ItdamLoadingPlaceholder(modifier = contentModifier)
            }

            uiState.isLoadFailed -> {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                    ItdamLoadError(onRetry = actions.onRetry)
                }
            }

            else -> {
                VisitCardList(uiState = uiState, actions = actions, modifier = contentModifier)
            }
        }
    }
}

@Composable
private fun VisitCardList(
    uiState: VisitListUiState,
    actions: VisitListActions,
    modifier: Modifier = Modifier,
) {
    val cards = uiState.result.cards
    val spacing = ItdamTheme.spacing
    LazyColumn(
        modifier = modifier,
        // 맨 아래 카드가 [+]에 가리지 않도록 아래를 [+] 높이만큼 더 띄움
        contentPadding = PaddingValues(start = spacing.xl, top = spacing.xl, end = spacing.xl, bottom = spacing.xl + AddButtonSize),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        if (cards.isEmpty()) {
            item { EmptyText(tab = uiState.tab) }
        }
        items(cards, key = { it.id }) { card ->
            VisitListCard(
                card = card,
                today = uiState.today,
                onEdit = { actions.onEditSchedule(card.id) },
                onAction = { action -> actions.onVisitAction(card, action) },
            )
        }
    }
}

/**
 * 빈 목록 문구, [전체] · [예약]은 "예정된 진료가 없어요", [지난 진료]는 "아직 진료 기록이 없어요"
 * 임시 - 기간을 골라 빈 목록의 문구 확정되면 교체, 지금은 탭 문구 그대로
 */
@Composable
private fun EmptyText(tab: VisitListTab) {
    Text(
        text = if (tab == VisitListTab.PAST) NO_PAST_VISIT_TEXT else NO_UPCOMING_VISIT_TEXT,
        style = ItdamTheme.typography.regular16,
        color = ItdamTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = ItdamTheme.spacing.xl),
    )
}

/** 진료 카드 하나, 위쪽 줄에 남은 날 칩 · [일정 변경] 또는 '진료 완료', 그 아래 병원 · 날짜 · 버튼 (High fi 03-01) */
@Composable
private fun VisitListCard(
    card: VisitCard,
    today: LocalDate,
    onEdit: () -> Unit,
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (card.isPast) CompletedTag() else DaysLeftChip(daysLeft = card.daysLeft(today))
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
            // 지난 진료의 날짜 · 병원은 고치지 않아 [일정 변경]은 다가오는 진료에만
            if (!card.isPast) EditScheduleButton(onClick = onEdit)
        }
        Text(text = card.hospitalName, style = ItdamTheme.typography.semiBold20, color = ItdamTheme.colors.textPrimary)
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(text = card.visitDateTimeText(), style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textTertiary)
        Spacer(modifier = Modifier.height(spacing.lg))
        VisitCardButtons(actions = card.actions, onAction = onAction)
    }
}

/** 지난 진료 카드의 '진료 완료' 표시, 남은 날 칩과 같은 크기에 회색 */
@Composable
private fun CompletedTag() {
    Box(
        modifier =
            Modifier
                .heightIn(min = TagHeight)
                .background(ItdamTheme.colors.bgSurfaceSubtle, CircleShape)
                .padding(horizontal = ItdamTheme.spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = COMPLETED_TEXT, style = ItdamTheme.typography.medium12, color = ItdamTheme.colors.textSecondary)
    }
}

/** 다가오는 진료 카드 오른쪽 위 [일정 변경], 달력 아이콘과 회색 바탕 */
@Composable
private fun EditScheduleButton(onClick: () -> Unit) {
    // High fi 모서리 5.36을 디자인 시스템 xs로 맞춤
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)
    Row(
        modifier =
            Modifier
                .minimumInteractiveComponentSize()
                .clip(shape)
                .background(ItdamTheme.colors.bgCanvas, shape)
                .clickable(role = Role.Button, onClick = onClick)
                // High fi 위아래 7 · 좌우 15를 디자인 시스템 sm · lg로 맞춤
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_calendar),
            contentDescription = null,
            tint = ItdamTheme.colors.iconSecondary,
            modifier = Modifier.size(EditIconSize),
        )
        Text(text = EDIT_SCHEDULE_TEXT, style = ItdamTheme.typography.medium12, color = ItdamTheme.colors.textSecondary)
    }
}

private const val TITLE = "진료 일정"
private const val ADD_SCHEDULE_DESCRIPTION = "일정 추가"
private const val EDIT_SCHEDULE_TEXT = "일정 변경"
private const val COMPLETED_TEXT = "진료 완료"
private const val NO_UPCOMING_VISIT_TEXT = "예정된 진료가 없어요"
private const val NO_PAST_VISIT_TEXT = "아직 진료 기록이 없어요"

/** [+] 크기, 03-01 High fi 64 (홈은 51) */
private val AddButtonSize = 64.dp

/** [일정 변경] 달력 아이콘 크기, High fi 16 */
private val EditIconSize = 16.dp

/** '진료 완료' 높이, 남은 날 칩과 같은 High fi 17 */
private val TagHeight = 17.dp

private const val LARGE_FONT_SCALE = 2f
private val previewToday = LocalDate(2026, 11, 20)
private val previewCards =
    listOf(
        VisitCard("1", LocalDate(2026, 11, 22), LocalTime(14, 0), "예시내과", VisitCardStatus.BEFORE_MEMO),
        VisitCard("2", LocalDate(2026, 10, 25), LocalTime(14, 0), "예시내과", VisitCardStatus.COMPLETED, hasSummary = true),
        VisitCard("3", LocalDate(2026, 9, 27), LocalTime(10, 0), "예시정형외과", VisitCardStatus.COMPLETED),
    )
private val previewActions = VisitListActions({}, {}, {}, { _, _ -> }, {})

@Preview
@Composable
private fun VisitListScreenPreview() {
    ItdamTheme {
        VisitListScreen(
            uiState = VisitListUiState(today = previewToday, cards = previewCards, isLoading = false),
            actions = previewActions,
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun VisitListScreenLargeFontPreview() {
    ItdamTheme {
        VisitListScreen(
            uiState = VisitListUiState(today = previewToday, cards = previewCards, isLoading = false),
            actions = previewActions,
        )
    }
}
