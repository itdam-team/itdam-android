package com.itdam.app.feature.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonSize
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamScreenFab
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.ScreenFabSpace
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.rule.weekDatesOf
import com.itdam.app.domain.rule.weekStartOf
import com.itdam.app.feature.home.fullDayText
import com.itdam.app.feature.home.homeShadow
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.yearMonth
import org.koin.compose.viewmodel.koinViewModel

/** 04-01 복약 일정 · 복약 기록, 달력에서 고른 날짜의 시간대별 복약 체크 */
@Composable
internal fun MedicationRecordScreen(
    onBack: () -> Unit,
    onOpenMedicationList: () -> Unit,
    onRegisterMedication: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MedicationRecordViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        // 토스트가 떠 있는 동안에도 다음 알림을 받도록 따로 띄움
        viewModel.saveFailures.collect { launch { toastHostState.showSaveFailedToast() } }
    }
    // 약을 등록하고 돌아오면 다시 불러옴
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    MedicationRecordScreen(
        uiState = uiState,
        actions =
            MedicationRecordActions(
                onBack = onBack,
                onOpenMedicationList = onOpenMedicationList,
                onRegister = onRegisterMedication,
                onRetry = viewModel::load,
                onRetryCalendar = viewModel::retryCalendar,
                onToday = viewModel::goToToday,
                onDateClick = viewModel::selectDate,
                onMoveWeek = viewModel::moveWeek,
                onMoveMonth = viewModel::moveMonth,
                onToggleCalendar = viewModel::toggleCalendar,
                checks =
                    MedicationCheckActions(
                        onTimeSlotTap = viewModel::onTimeSlotTap,
                        onBundleTap = viewModel::onBundleTap,
                        onToggleExpanded = viewModel::toggleExpanded,
                        onMedicationTap = viewModel::onMedicationTap,
                    ),
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    uiState.currentConfirmation?.let { confirmation ->
        // 여러 묶음이면 답할 때마다 다음 묶음의 팝업으로 바뀜
        key(confirmation) {
            AsNeededConfirmDialog(confirmation = confirmation, onAnswer = viewModel::answerConfirmation)
        }
    }
}

/** 04-01에서 사용자가 누르는 일 묶음 */
private class MedicationRecordActions(
    val onBack: () -> Unit,
    val onOpenMedicationList: () -> Unit,
    val onRegister: () -> Unit,
    val onRetry: () -> Unit,
    val onRetryCalendar: () -> Unit,
    val onToday: () -> Unit,
    val onDateClick: (LocalDate) -> Unit,
    val onMoveWeek: (Int) -> Unit,
    val onMoveMonth: (Int) -> Unit,
    val onToggleCalendar: () -> Unit,
    val checks: MedicationCheckActions,
)

@Composable
private fun MedicationRecordScreen(
    uiState: MedicationRecordUiState,
    actions: MedicationRecordActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgCanvas,
        topBar = {
            MedicationScheduleHeader(
                selectedTab = MedicationScheduleTab.RECORD,
                onBack = actions.onBack,
                onSelectTab = { actions.onOpenMedicationList() },
                trailing = {
                    CalendarToggle(isExpanded = uiState.expandedMonth != null, onClick = actions.onToggleCalendar)
                },
            )
        },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
        floatingActionButton = {
            ItdamScreenFab(description = ADD_DESCRIPTION, onClick = actions.onRegister)
        },
    ) { innerPadding ->
        // 기록이 시스템 내비게이션 바 뒤까지 이어지도록 아래 여백은 스크롤 끝에만 둠
        Column(
            modifier =
                Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
        ) {
            CalendarPanel(uiState = uiState, actions = actions)
            RecordContent(
                uiState = uiState,
                actions = actions,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ItdamTheme.spacing.lg)
                        .padding(
                            top = PanelToContentSpacing,
                            // 맨 아래 묶음이 [+]에 가리지 않도록 [+] 높이만큼 더 띄움
                            bottom = innerPadding.calculateBottomPadding() + ItdamTheme.spacing.xl + ScreenFabSpace,
                        ),
            )
        }
    }
}

/** 머리글 오른쪽의 『달력 열기』 · 『달력 접기』, 화면정의서 04-01의 펼치기 · 접기 버튼 */
@Composable
private fun CalendarToggle(
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .heightIn(min = MinTouchSize)
                .contentPressClickable(onClick = onClick, touchPadding = PaddingValues(horizontal = ItdamTheme.spacing.lg)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isExpanded) COLLAPSE_CALENDAR_TEXT else EXPAND_CALENDAR_TEXT,
            style = ItdamTheme.typography.semiBold14,
            color = ItdamTheme.colors.textDisabled,
        )
    }
}

/** 주간 띠나 펼친 월간 달력을 담은 흰 판, 아래 두 모서리가 둥긂, 달력을 불러오지 못하면 그 아래에 다시 시도 */
@Composable
private fun CalendarPanel(
    uiState: MedicationRecordUiState,
    actions: MedicationRecordActions,
) {
    val shape = RoundedCornerShape(bottomStart = ItdamTheme.radius.xxl, bottomEnd = ItdamTheme.radius.xxl)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .homeShadow(shape)
                .background(ItdamTheme.colors.bgSurface, shape)
                .padding(horizontal = ItdamTheme.spacing.xl)
                .padding(bottom = ItdamTheme.spacing.lg),
    ) {
        val month = uiState.expandedMonth
        if (month == null) {
            MedicationWeekCalendar(
                weekDates = uiState.weekDates,
                today = uiState.today,
                selectedDate = uiState.selectedDate,
                visitDays = uiState.visitDays,
                progress = uiState.progress,
                onDateClick = actions.onDateClick,
                onMoveWeek = actions.onMoveWeek,
                showDividers = false,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            MedicationMonthCalendar(
                month = month,
                weeks = uiState.monthWeeks,
                today = uiState.today,
                selectedDate = uiState.selectedDate,
                visitDays = uiState.visitDays,
                progress = uiState.progress,
                onDateClick = actions.onDateClick,
                onMoveMonth = actions.onMoveMonth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // 고리가 비어 보여도 기록이 없는 것과 구분되도록 달력 아래에 다시 시도를 둠
        if (uiState.isCalendarLoadFailed) {
            ItdamLoadError(
                onRetry = actions.onRetryCalendar,
                modifier = Modifier.fillMaxWidth().padding(top = ItdamTheme.spacing.lg),
            )
        }
    }
}

/** 고른 날짜의 시간대 카드, 오늘이 아니거나 고른 날짜가 달력에 보이지 않으면 위에 그 날짜와 [오늘] */
@Composable
private fun RecordContent(
    uiState: MedicationRecordUiState,
    actions: MedicationRecordActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (uiState.showsSelectedDate) {
            OtherDateTitle(date = uiState.selectedDate, onToday = actions.onToday)
            Spacer(modifier = Modifier.height(ItdamTheme.spacing.lg))
        }
        when {
            uiState.loadState == LoadState.Loading -> {
                MedicationRecordSkeleton()
            }

            uiState.loadState == LoadState.LoadFailed -> {
                ItdamLoadError(onRetry = actions.onRetry, modifier = Modifier.fillMaxWidth())
            }

            uiState.hasNoMedication -> {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(ItdamTheme.colors.bgSurface, RoundedCornerShape(ItdamTheme.radius.xxl))
                            .padding(ItdamTheme.spacing.xl),
                ) {
                    if (uiState.hasOnlyOtherDayMedication) {
                        NoMedicationOnDayText()
                    } else {
                        NoMedicationContent(onRegister = actions.onRegister)
                    }
                }
            }

            else -> {
                MedicationCheckList(
                    timeSlots = uiState.timeSlotSections,
                    asNeededOnly = uiState.asNeededOnlySection,
                    expandedBundleKeys = uiState.expandedBundleKeys,
                    canEdit = uiState.canEditChecks,
                    actions = actions.checks,
                    layout = MedicationCheckLayout.OutlinedCards,
                )
            }
        }
    }
}

@Composable
private fun OtherDateTitle(
    date: LocalDate,
    onToday: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = ItdamTheme.spacing.xs),
    ) {
        Text(text = date.fullDayText(), style = ItdamTheme.typography.semiBold20, color = ItdamTheme.colors.textPrimary)
        ItdamButton(text = TODAY_TEXT, onClick = onToday, type = ItdamButtonType.Secondary, size = ItdamButtonSize.Small)
    }
}

private const val ADD_DESCRIPTION = "약 추가"
private const val TODAY_TEXT = "오늘"
private const val EXPAND_CALENDAR_TEXT = "달력 열기"
private const val COLLAPSE_CALENDAR_TEXT = "달력 접기"

// High fi 29를 토큰 조합 xl + sm으로 맞춤
private val PanelToContentSpacing = 28.dp

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_PLANNED = 4

private val PreviewUiState =
    weekStartOf(PreviewMedicationDate).let { weekStart ->
        MedicationRecordUiState(
            today = PreviewMedicationDate,
            weekStart = weekStart,
            selectedDate = PreviewMedicationDate,
            visitDays = setOf(weekDatesOf(weekStart).last()),
            loadedProgress =
                weekDatesOf(weekStart).withIndex().associate { (index, date) ->
                    date to DailyMedicationProgress(date, plannedCount = PREVIEW_PLANNED, checkedCount = index)
                },
            loadState = LoadState.Loaded,
            loadedChecks = PreviewDailyChecks,
            expandedBundleKeys =
                PreviewDailyChecks.timeSlots.first().let { slot -> setOf(expandedKey(slot.timeSlot, slot.bundles.last())) },
        )
    }

private val PreviewActions =
    MedicationRecordActions(
        onBack = {},
        onOpenMedicationList = {},
        onRegister = {},
        onRetry = {},
        onRetryCalendar = {},
        onToday = {},
        onDateClick = {},
        onMoveWeek = {},
        onMoveMonth = {},
        onToggleCalendar = {},
        checks = PreviewMedicationCheckActions,
    )

@Composable
private fun MedicationRecordPreviewContent(uiState: MedicationRecordUiState) {
    ItdamTheme {
        MedicationRecordScreen(uiState = uiState, actions = PreviewActions, toastHostState = SnackbarHostState())
    }
}

@Preview
@Composable
private fun MedicationRecordScreenPreview() {
    MedicationRecordPreviewContent(PreviewUiState)
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun MedicationRecordScreenLargeFontPreview() {
    MedicationRecordPreviewContent(PreviewUiState.copy(selectedDate = PreviewMedicationDate.minus(1, DateTimeUnit.DAY)))
}

@Preview
@Composable
private fun MedicationRecordScreenEmptyPreview() {
    MedicationRecordPreviewContent(
        PreviewUiState.copy(loadedChecks = PreviewDailyChecks.copy(timeSlots = emptyList(), hasRegisteredMedication = false)),
    )
}

@Preview
@Composable
private fun MedicationRecordScreenOtherDayMedicationPreview() {
    MedicationRecordPreviewContent(PreviewUiState.copy(loadedChecks = PreviewDailyChecks.copy(timeSlots = emptyList())))
}

@Preview
@Composable
private fun MedicationRecordScreenMonthPreview() {
    MedicationRecordPreviewContent(PreviewUiState.copy(expandedMonth = PreviewMedicationDate.yearMonth))
}
