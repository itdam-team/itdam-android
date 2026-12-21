package com.itdam.app.feature.visit

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.R
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import com.itdam.app.domain.rule.daysLeft
import com.itdam.app.feature.home.HomeCardButton
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.koin.compose.viewmodel.koinViewModel

/**
 * 03-04 진료 선택, 예정된 진료 가운데 하나를 골라 03-05 커닝페이퍼를 엶
 * 예정된 진료가 없으면 목록 대신 캐릭터와 [진료 일정 추가하기] 표시
 */
@Composable
internal fun VisitSelectScreen(
    onSelect: (visitId: String, isToday: Boolean) -> Unit,
    onAddSchedule: () -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VisitSelectViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    // 다른 화면에서 일정을 바꾸고 돌아오면 다시 불러옴
    LifecycleResumeEffect(viewModel) {
        viewModel.load()
        onPauseOrDispose {}
    }
    VisitSelectScreen(
        uiState = uiState,
        actions =
            VisitSelectActions(
                onSelect = { visit -> onSelect(visit.id, visit.date == uiState.today) },
                onAddSchedule = onAddSchedule,
                onBack = onBack,
                onClose = onClose,
                onRetry = viewModel::load,
            ),
        modifier = modifier,
    )
}

/** 03-04 화면에서 사용자가 누르는 일 묶음 */
private class VisitSelectActions(
    val onSelect: (VisitCard) -> Unit,
    val onAddSchedule: () -> Unit,
    val onBack: () -> Unit,
    val onClose: () -> Unit,
    val onRetry: () -> Unit,
)

@Composable
private fun VisitSelectScreen(
    uiState: VisitSelectUiState,
    actions: VisitSelectActions,
    modifier: Modifier = Modifier,
) {
    val visits = uiState.visits
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = actions.onBack, onClose = actions.onClose) },
        bottomBar = { if (!visits.isNullOrEmpty()) AddIfNotInListButton(onClick = actions.onAddSchedule) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when {
            uiState.isLoadFailed -> {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                    ItdamLoadError(onRetry = actions.onRetry)
                }
            }

            visits == null -> {
                ItdamLoadingPlaceholder(modifier = contentModifier)
            }

            visits.isEmpty() -> {
                NoVisitContent(onAddSchedule = actions.onAddSchedule, modifier = contentModifier)
            }

            else -> {
                VisitCards(visits = visits, today = uiState.today, onSelect = actions.onSelect, modifier = contentModifier)
            }
        }
    }
}

@Composable
private fun VisitCards(
    visits: List<VisitCard>,
    today: LocalDate,
    onSelect: (VisitCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(all = spacing.xl),
        // High fi 카드 사이 13을 디자인 시스템 md로 맞춤
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        item { SelectHeader(count = visits.size) }
        items(visits, key = { it.id }) { visit ->
            VisitSelectCard(visit = visit, daysLeft = visit.daysLeft(today), onClick = { onSelect(visit) })
        }
    }
}

@Composable
private fun SelectHeader(count: Int) {
    val spacing = ItdamTheme.spacing
    Column(
        // High fi 제목은 카드보다 3.7 안쪽이고 첫 카드와 24 떨어짐, 카드 사이 md에 sm을 더해 xl로 맞춤
        modifier = Modifier.padding(start = spacing.xs, bottom = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Text(
            text = SELECT_TITLE,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "$COUNT_PREFIX$count$COUNT_SUFFIX",
            style = ItdamTheme.typography.medium14,
            color = ItdamTheme.colors.textTertiary,
        )
    }
}

/** 진료 카드 하나, 남은 날 칩 아래에 병원과 날짜 · 시각, 한 줄에 다 들어가지 않으면 날짜를 병원 아래로 내림 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisitSelectCard(
    visit: VisitCard,
    daysLeft: Int,
    onClick: () -> Unit,
) {
    val spacing = ItdamTheme.spacing
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(ItdamTheme.colors.bgCanvas, shape)
                .clickable(role = Role.Button, onClick = onClick)
                // High fi 좌우 17.5 · 위아래 19를 디자인 시스템 lg · xl로 맞춤
                .padding(horizontal = spacing.lg, vertical = spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        DaysLeftChip(daysLeft = daysLeft)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = visit.hospitalName,
                style = ItdamTheme.typography.semiBold16,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.padding(end = spacing.xs),
            )
            Text(
                text = visit.visitDateTimeText(separator = VISIT_TIME_SPACE),
                style = ItdamTheme.typography.medium14,
                color = ItdamTheme.colors.textTertiary,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

/** 화면 아래에 고정한 밑줄 글자 버튼 → 03-02 */
@Composable
private fun AddIfNotInListButton(onClick: () -> Unit) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .clip(RoundedCornerShape(ItdamTheme.radius.md))
                    .clickable(role = Role.Button, onClick = onClick)
                    .heightIn(min = MinTouchSize)
                    .padding(horizontal = ItdamTheme.spacing.sm),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = ADD_IF_NOT_IN_LIST_TEXT,
                style = ItdamTheme.typography.medium14,
                color = ItdamTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
}

/** 예정된 진료가 없을 때, 가운데에 캐릭터와 안내 · [진료 일정 추가하기] → 03-02 */
@Composable
private fun NoVisitContent(
    onAddSchedule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    // 화면 높이를 채운 뒤 가운데에 두고, 글자가 커져 넘치면 스크롤
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .heightIn(min = maxHeight)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(all = spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
            // 꾸미는 그림이라 화면 읽기에서 건너뜀
            Image(painter = painterResource(R.drawable.img_doctor_sad), contentDescription = null)
            // High fi 26, 간격 토큰에 맞는 값이 없어 xl + xs로 맞춤
            Spacer(modifier = Modifier.height(spacing.xl + spacing.xs))
            Text(
                text = NO_VISIT_TITLE,
                style = ItdamTheme.typography.semiBold20,
                color = ItdamTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.sm))
            Text(
                text = NO_VISIT_GUIDE,
                style = ItdamTheme.typography.medium14,
                color = ItdamTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
            )
            // High fi 24를 디자인 시스템 xl로 맞춤
            Spacer(modifier = Modifier.height(spacing.xl))
            HomeCardButton(
                text = ADD_SCHEDULE_TEXT,
                containerColor = ItdamTheme.colors.bgInverse,
                onClick = onAddSchedule,
                iconRes = R.drawable.ic_calendar_outline,
                // High fi 좌우 39.5를 화면 여백 xl에 xl을 더해 맞춤
                modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.xl),
            )
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        }
    }
}

private const val TITLE = "진료 선택"
private const val SELECT_TITLE = "어느 진료인가요?"
private const val COUNT_PREFIX = "예정된 진료가 "
private const val COUNT_SUFFIX = "개 있어요"
private const val ADD_IF_NOT_IN_LIST_TEXT = "목록에 없다면 진료 일정을 추가해보세요"
private const val NO_VISIT_TITLE = "예정된 진료가 없어요"
private const val NO_VISIT_GUIDE = "새로운 진료 일정을 추가해보세요"
private const val ADD_SCHEDULE_TEXT = "진료 일정 추가하기"

private const val LARGE_FONT_SCALE = 2f
private val previewToday = LocalDate(year = 2026, month = 11, day = 22)
private val previewVisits =
    listOf(
        VisitCard(
            id = "preview-1",
            date = previewToday,
            time = LocalTime(hour = 14, minute = 0),
            hospitalName = "예시내과",
            status = VisitCardStatus.VISIT_DAY,
        ),
        VisitCard(
            id = "preview-2",
            date = LocalDate(year = 2026, month = 11, day = 27),
            hospitalName = "예시정형외과",
            status = VisitCardStatus.BEFORE_MEMO,
        ),
    )

@Composable
private fun PreviewContent(visits: List<VisitCard>) {
    ItdamTheme {
        VisitSelectScreen(
            uiState = VisitSelectUiState(today = previewToday, visits = visits),
            actions = VisitSelectActions(onSelect = {}, onAddSchedule = {}, onBack = {}, onClose = {}, onRetry = {}),
        )
    }
}

@Preview
@Composable
private fun VisitSelectScreenPreview() {
    PreviewContent(visits = previewVisits)
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun VisitSelectScreenLargeFontPreview() {
    PreviewContent(visits = previewVisits)
}

@Preview
@Composable
private fun VisitSelectScreenNoVisitPreview() {
    PreviewContent(visits = emptyList())
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun VisitSelectScreenNoVisitLargeFontPreview() {
    PreviewContent(visits = emptyList())
}
