package com.itdam.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.R
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.PreviewWindowInsets
import com.itdam.app.designsystem.component.SkeletonAppearance
import com.itdam.app.designsystem.component.iconPressClickable
import com.itdam.app.designsystem.component.rememberSkeletonAppearance
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.rule.VisitCardAction
import com.itdam.app.domain.rule.weekStartOf
import com.itdam.app.feature.medication.AsNeededConfirmDialog
import com.itdam.app.feature.medication.MedicationCheckActions
import com.itdam.app.feature.medication.MedicationWeekCalendar
import com.itdam.app.feature.medication.PreviewMedicationCheckActions
import com.itdam.app.feature.questionnaire.LoadState
import com.itdam.app.feature.visit.opensCheatSheetWritingAhead
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

/**
 * 02-01 홈, 머리글 · 주간 달력 · 진료 카드 · 고른 날짜의 약 구역 표시
 * 아래의 건강 카드 바와 02-02 추가 메뉴는 [bottomBar] · [contentOverlay]로 받아 홈 위에 겹침, 바에는 기본 정보의 이름을 넘김
 */
@Composable
internal fun HomeScreen(
    onOpenMore: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenVisitList: () -> Unit,
    onOpenCheatSheet: (visitId: String, isWritingAhead: Boolean) -> Unit,
    onOpenVisitSummary: (String) -> Unit,
    onAddVisitSchedule: () -> Unit,
    onOpenMedicationList: () -> Unit,
    onRegisterMedication: () -> Unit,
    onResumeDraft: (InputDraftKey) -> Unit,
    bottomBar: @Composable (userName: String?) -> Unit,
    contentOverlay: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        // 토스트가 떠 있는 동안에도 다음 실패를 받아 새 토스트로 바꾸도록 따로 띄움
        viewModel.saveFailures.collect { launch { toastHostState.showSaveFailedToast() } }
    }
    // 다른 화면에서 진료 · 약을 바꾸고 돌아오면 다시 불러옴
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    HomeScreen(
        uiState = uiState,
        actions =
            HomeActions(
                onOpenMore = onOpenMore,
                onOpenNotifications = onOpenNotifications,
                onRetry = viewModel::load,
                onDateClick = viewModel::selectDate,
                onMoveWeek = viewModel::moveWeek,
                onRetryCalendar = viewModel::retryCalendar,
                onViewAllVisits = onOpenVisitList,
                // 화면정의서 02-01: 메모 작성 · 메모 추가 · 진료 시작은 03-05 커닝페이퍼, 진료 요약 작성은 03-09
                onVisitAction = { card, action ->
                    when (action) {
                        VisitCardAction.WRITE_SUMMARY, VisitCardAction.VIEW_SUMMARY -> onOpenVisitSummary(card.id)
                        else -> onOpenCheatSheet(card.id, action.opensCheatSheetWritingAhead)
                    }
                },
                onAddVisit = onAddVisitSchedule,
                medication =
                    HomeMedicationActions(
                        onViewAll = onOpenMedicationList,
                        onToday = viewModel::goToToday,
                        onRetry = viewModel::retryMedication,
                        onRegister = onRegisterMedication,
                        checks =
                            MedicationCheckActions(
                                onTimeSlotTap = viewModel::onTimeSlotTap,
                                onBundleTap = viewModel::onBundleTap,
                                onToggleExpanded = viewModel::toggleExpanded,
                                onMedicationTap = viewModel::onMedicationTap,
                            ),
                    ),
            ),
        toastHostState = toastHostState,
        bottomBar = { bottomBar(uiState.userName) },
        contentOverlay = contentOverlay,
        modifier = modifier,
    )

    uiState.draftToResume?.let { draft ->
        ResumeDraftDialog(
            onLater = viewModel::answerResume,
            onResume = {
                viewModel.answerResume()
                onResumeDraft(draft)
            },
        )
    }
    uiState.currentConfirmation?.let { confirmation ->
        // 여러 묶음이면 답할 때마다 다음 묶음의 팝업으로 바뀜
        key(confirmation) {
            AsNeededConfirmDialog(confirmation = confirmation, onAnswer = viewModel::answerConfirmation)
        }
    }
}

/** 02-01 홈에서 사용자가 누르는 일 묶음 */
private class HomeActions(
    val onOpenMore: () -> Unit,
    val onOpenNotifications: () -> Unit,
    val onRetry: () -> Unit,
    val onDateClick: (LocalDate) -> Unit,
    val onMoveWeek: (Int) -> Unit,
    val onRetryCalendar: () -> Unit,
    val onViewAllVisits: () -> Unit,
    val onVisitAction: (VisitCard, VisitCardAction) -> Unit,
    val onAddVisit: () -> Unit,
    val medication: HomeMedicationActions,
)

@Composable
private fun HomeScreen(
    uiState: HomeUiState,
    actions: HomeActions,
    toastHostState: SnackbarHostState,
    bottomBar: @Composable () -> Unit,
    contentOverlay: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    contentWindowInsets: WindowInsets = NoContentInsets,
) {
    // 머리글의 흰 판이 상태 표시줄 뒤까지 깔리도록 Scaffold 여백 대신 판 안에서 상태 표시줄 높이만큼 띄움
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgCanvas,
        bottomBar = bottomBar,
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
        contentWindowInsets = contentWindowInsets,
    ) { innerPadding ->
        // 홈이 건강 카드 바의 둥근 모서리와 [+] 뒤로 지나가도록 아래 여백은 스크롤 끝에만 둠
        val bottomBarHeight = innerPadding.calculateBottomPadding()
        val isLoading = uiState.loadState == LoadState.Loading || uiState.medicationLoadState == LoadState.Loading
        val skeletonAppearance = rememberSkeletonAppearance(isLoading)
        Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding()).fillMaxSize()) {
            if (uiState.loadState == LoadState.Loaded) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    HeaderPanel(uiState = uiState, actions = actions)
                    Spacer(modifier = Modifier.height(PanelToSectionSpacing))
                    HomeVisitSection(
                        headline = uiState.headline,
                        cards = uiState.upcomingVisitCards,
                        today = uiState.today,
                        onViewAll = actions.onViewAllVisits,
                        onCardAction = actions.onVisitAction,
                        onAddVisit = actions.onAddVisit,
                    )
                    Spacer(modifier = Modifier.height(SectionSpacing))
                    HomeMedicationSection(uiState = uiState, actions = actions.medication, skeletonAppearance = skeletonAppearance)
                    Spacer(modifier = Modifier.height(BottomSpacing + bottomBarHeight))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    HeaderPanel(uiState = uiState, actions = actions)
                    LoadingOrError(
                        loadState = uiState.loadState,
                        bottomBarHeight = bottomBarHeight,
                        skeletonAppearance = skeletonAppearance,
                        onRetry = actions.onRetry,
                    )
                }
            }
            // 스크롤한 내용이 상태 표시줄 밑으로 비치지 않도록 그 자리에 흰 배경을 고정
            Spacer(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(ItdamTheme.colors.bgSurface),
            )
            contentOverlay()
        }
    }
}

@Composable
private fun ColumnScope.LoadingOrError(
    loadState: LoadState,
    bottomBarHeight: Dp,
    skeletonAppearance: SkeletonAppearance,
    onRetry: () -> Unit,
) {
    val contentModifier = Modifier.fillMaxWidth().weight(1f)
    if (loadState == LoadState.LoadFailed) {
        ItdamLoadError(
            onRetry = onRetry,
            modifier = contentModifier.padding(bottom = bottomBarHeight).padding(ItdamTheme.spacing.xl).wrapContentSize(Alignment.Center),
        )
    } else {
        // 불러온 뒤의 내용처럼 건강 카드 바의 둥근 모서리 뒤까지 이어짐
        HomeSkeleton(modifier = contentModifier, appearance = skeletonAppearance)
    }
}

/** 머리글과 주간 달력을 담은 흰 판, 아래에 옅은 그림자, 달력을 불러오지 못하면 그 아래에 다시 시도 */
@Composable
private fun HeaderPanel(
    uiState: HomeUiState,
    actions: HomeActions,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .homeShadow(RectangleShape)
                .background(ItdamTheme.colors.bgSurface)
                .statusBarsPadding()
                .padding(bottom = ItdamTheme.spacing.xl),
    ) {
        HomeHeader(today = uiState.today, onOpenNotifications = actions.onOpenNotifications, onOpenMore = actions.onOpenMore)
        // High fi 날짜 글자와 달력 사이 30 가운데 머리글 줄의 위아래 여백 14를 뺀 값
        Spacer(modifier = Modifier.height(ItdamTheme.spacing.lg))
        MedicationWeekCalendar(
            weekDates = uiState.weekDates,
            today = uiState.today,
            selectedDate = uiState.selectedDate,
            visitDays = uiState.visitDays,
            progress = uiState.progress,
            onDateClick = actions.onDateClick,
            onMoveWeek = actions.onMoveWeek,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CalendarHorizontalPadding),
        )
        // 고리가 비어 보여도 기록이 없는 것과 구분되도록 달력 아래에 다시 시도를 둠
        // 홈 전체를 불러오지 못했을 때는 아래의 다시 시도 하나만 보임
        if (uiState.isCalendarLoadFailed && uiState.loadState == LoadState.Loaded) {
            ItdamLoadError(
                onRetry = actions.onRetryCalendar,
                modifier = Modifier.fillMaxWidth().padding(top = ItdamTheme.spacing.lg),
            )
        }
    }
}

/** 머리글, 왼쪽에 오늘 날짜 하나, 오른쪽에 종 → 06-04 알림 · ≡ → 06-01 더보기 */
@Composable
private fun HomeHeader(
    today: LocalDate,
    onOpenNotifications: () -> Unit,
    onOpenMore: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = HeaderHeight)
                .padding(start = ItdamTheme.spacing.xl, end = ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = today.headerText(),
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        // 누르는 영역 48을 지키면서 High fi 아이콘 사이 간격 8에 맞추려고 종을 오른쪽으로 겹쳐 둠
        HeaderIconButton(
            iconRes = R.drawable.ic_bell,
            description = NOTIFICATIONS_DESCRIPTION,
            onClick = onOpenNotifications,
            modifier = Modifier.offset(x = ItdamTheme.spacing.sm),
        )
        HeaderIconButton(iconRes = R.drawable.ic_menu, description = MORE_DESCRIPTION, onClick = onOpenMore)
    }
}

@Composable
private fun HeaderIconButton(
    iconRes: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(MinTouchSize)
                .iconPressClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = ItdamTheme.colors.iconDefault,
            modifier = Modifier.size(HeaderIconSize),
        )
    }
}

/** 홈의 흰 판 · 카드 그림자, High fi 검정 4% · 아래로 2 · 흐림 4 */
internal fun Modifier.homeShadow(shape: Shape): Modifier =
    dropShadow(shape, Shadow(radius = ShadowBlur, color = ShadowColor, offset = DpOffset(x = 0.dp, y = ShadowOffsetY)))

private const val NOTIFICATIONS_DESCRIPTION = "알림"
private const val MORE_DESCRIPTION = "더보기"

// High fi 상태 표시줄 아래 머리글 줄 높이
private val HeaderHeight = 56.dp
private val HeaderIconSize = 32.dp

// High fi 달력 좌우 29 · 30을 토큰 조합 xl + sm으로 맞춤
private val CalendarHorizontalPadding = 28.dp

// 구역 제목 줄은 누르는 영역 48이 High fi 글자 줄 28보다 위아래로 10씩 커서, High fi 간격 33 · 24 · 16에서 그만큼 뺀 값
internal val PanelToSectionSpacing = 24.dp
internal val SectionSpacing = 14.dp
internal val TitleToCardSpacing = 6.dp
private val BottomSpacing = 24.dp
private val ShadowBlur = 4.dp
private val ShadowOffsetY = 2.dp
private const val SHADOW_ALPHA = 0.04f
private val ShadowColor = Color.Black.copy(alpha = SHADOW_ALPHA)
private val NoContentInsets = WindowInsets(0)

private const val LARGE_FONT_SCALE = 2f
private val PreviewToday = LocalDate(2026, 11, 18)

private val PreviewUiState =
    HomeUiState(
        today = PreviewToday,
        weekStart = weekStartOf(PreviewToday),
        selectedDate = PreviewToday,
        currentTimeSlot = MedicationTimeSlot.MORNING,
        loadState = LoadState.Loaded,
    )

private val PreviewActions =
    HomeActions(
        onOpenMore = {},
        onOpenNotifications = {},
        onRetry = {},
        onDateClick = {},
        onMoveWeek = {},
        onRetryCalendar = {},
        onViewAllVisits = {},
        onVisitAction = { _, _ -> },
        onAddVisit = {},
        medication =
            HomeMedicationActions(
                onViewAll = {},
                onToday = {},
                onRetry = {},
                onRegister = {},
                checks = PreviewMedicationCheckActions,
            ),
    )

@Composable
private fun HomeScreenPreviewContent(uiState: HomeUiState) {
    ItdamTheme {
        HomeScreen(
            uiState = uiState,
            actions = PreviewActions,
            toastHostState = SnackbarHostState(),
            bottomBar = {},
            contentOverlay = {},
            contentWindowInsets = PreviewWindowInsets,
        )
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    HomeScreenPreviewContent(PreviewUiState)
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun HomeScreenLargeFontPreview() {
    HomeScreenPreviewContent(PreviewUiState)
}

@Preview
@Composable
private fun HomeScreenLoadFailedPreview() {
    HomeScreenPreviewContent(PreviewUiState.copy(loadState = LoadState.LoadFailed))
}
