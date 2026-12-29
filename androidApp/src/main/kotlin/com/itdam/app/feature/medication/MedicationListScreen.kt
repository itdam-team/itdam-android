package com.itdam.app.feature.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.R
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogButtons
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamScreenFab
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.ScreenFabSpace
import com.itdam.app.designsystem.component.iconPressClickable
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.rule.isEndedOn
import com.itdam.app.domain.rule.summary
import com.itdam.app.domain.rule.toDraft
import com.itdam.app.domain.rule.toInput
import com.itdam.app.feature.home.homeShadow
import com.itdam.app.feature.questionnaire.LoadState
import com.itdam.app.platform.StayOnPush
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

/**
 * 04-02 복약 일정 · 먹는 약, 등록한 약봉투를 펼쳐 약을 보고 약 하나를 바로 고침
 * 묶음 줄의 연필은 약봉투 전체를 고치는 04-05로 [onEditBundle], 약 줄의 연필은 04-06 시트
 * 필요할 때 먹는 약만 있던 약봉투에 매일 먹는 약이 생기면 저장한 뒤 복약 알림을 받을지 물음
 */
@Composable
internal fun MedicationListScreen(
    onBack: () -> Unit,
    onOpenMedicationRecord: () -> Unit,
    onRegisterMedication: () -> Unit,
    onEditBundle: (bundleId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MedicationListViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val sheetToastHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                MedicationListEvent.SaveFailed -> launch { sheetToastHostState.showSaveFailedToast() }
                MedicationListEvent.NotificationSaveFailed -> launch { toastHostState.showSaveFailedToast() }
            }
        }
    }
    // 약을 등록하거나 약봉투를 고치고 돌아오면 다시 불러옴
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    StayOnPush(isNeeded = uiState.editing != null || uiState.notificationAskedBundleId != null || uiState.isSaving)

    MedicationListScreen(
        uiState = uiState,
        actions =
            MedicationListActions(
                onBack = onBack,
                onOpenMedicationRecord = onOpenMedicationRecord,
                onRegister = onRegisterMedication,
                onRetry = viewModel::load,
                onToggleExpanded = viewModel::toggleExpanded,
                onEditBundle = onEditBundle,
                onEditMedication = viewModel::editMedication,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    uiState.editing?.let { editing ->
        MedicationEditSheet(
            draft = editing.sheet.draft,
            startDate = editing.startDate,
            isNew = false,
            hasChanges = editing.sheet.hasChanges,
            onDraftChange = viewModel::changeDraft,
            onConfirm = viewModel::confirmMedication,
            onDismiss = viewModel::closeSheet,
            isSaving = uiState.isSaving,
            toastHostState = sheetToastHostState,
        )
    }
    if (uiState.notificationAskedBundleId != null) {
        ItdamDialog(onDismiss = viewModel::dismissNotificationDialog, title = NOTIFICATION_LABEL) {
            ItdamDialogButtons(
                dismissText = NOTIFICATION_OFF,
                onDismiss = viewModel::dismissNotificationDialog,
                confirmText = NOTIFICATION_ON,
                onConfirm = viewModel::enableNotification,
            )
        }
    }
    uiState.missing?.let { missing ->
        MissingMedicationDialog(missing = missing, onConfirm = viewModel::confirmMissing)
    }
}

/** 04-02에서 사용자가 누르는 일 묶음 */
private class MedicationListActions(
    val onBack: () -> Unit,
    val onOpenMedicationRecord: () -> Unit,
    val onRegister: () -> Unit,
    val onRetry: () -> Unit,
    val onToggleExpanded: (String) -> Unit,
    val onEditBundle: (String) -> Unit,
    val onEditMedication: (MedicationBundle, String) -> Unit,
)

@Composable
private fun MedicationListScreen(
    uiState: MedicationListUiState,
    actions: MedicationListActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val isEmpty = uiState.loadState == LoadState.Loaded && uiState.bundles.isEmpty()
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgCanvas,
        topBar = {
            MedicationScheduleHeader(
                selectedTab = MedicationScheduleTab.LIST,
                onBack = actions.onBack,
                onSelectTab = { actions.onOpenMedicationRecord() },
            )
        },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
        floatingActionButton = {
            // 등록한 약이 없으면 가운데의 [약 추가하기]만 보임
            if (!isEmpty) ItdamScreenFab(description = ADD_DESCRIPTION, onClick = actions.onRegister)
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(top = innerPadding.calculateTopPadding()).fillMaxSize()
        when {
            uiState.loadState == LoadState.Loading -> {
                Column(modifier = contentModifier) {
                    HeaderPanel()
                    MedicationListSkeleton()
                }
            }

            uiState.loadState == LoadState.LoadFailed -> {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) { ItdamLoadError(onRetry = actions.onRetry) }
            }

            isEmpty -> {
                NoMedication(onRegister = actions.onRegister, modifier = contentModifier)
            }

            else -> {
                BundleList(
                    uiState = uiState,
                    actions = actions,
                    bottomPadding = innerPadding,
                    modifier = contentModifier,
                )
            }
        }
    }
}

@Composable
private fun NoMedication(
    onRegister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(ItdamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = EMPTY_TEXT,
            style = ItdamTheme.typography.regular16,
            color = ItdamTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        MedicationAddButton(text = ADD, onClick = onRegister)
    }
}

@Composable
private fun BundleList(
    uiState: MedicationListUiState,
    actions: MedicationListActions,
    bottomPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val list = uiState.list
    val spacing = ItdamTheme.spacing
    LazyColumn(
        modifier = modifier,
        // 맨 아래 묶음이 [+]에 가리지 않도록 아래를 [+] 높이만큼 더 띄움
        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + spacing.xl + ScreenFabSpace),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        item(key = HEADER_KEY) { HeaderPanel() }
        item(key = TITLE_KEY) { ListTitle(medicationCount = list.medicationCount) }
        bundleItems(bundles = list.current, uiState = uiState, actions = actions)
        if (list.ended.isNotEmpty()) {
            item(key = ENDED_KEY) { SectionTitle(text = ENDED_TEXT) }
            bundleItems(bundles = list.ended, uiState = uiState, actions = actions)
        }
    }
}

private fun LazyListScope.bundleItems(
    bundles: List<MedicationBundle>,
    uiState: MedicationListUiState,
    actions: MedicationListActions,
) {
    items(bundles, key = { it.id }) { bundle ->
        BundleItem(
            bundle = bundle,
            today = uiState.today,
            isExpanded = bundle.id in uiState.expandedBundleIds,
            actions = actions,
            modifier = Modifier.padding(horizontal = ItdamTheme.spacing.xl),
        )
    }
}

/** 머리글 아래로 이어지는 흰 판, 아래 두 모서리가 둥긂 */
@Composable
private fun HeaderPanel() {
    val shape = RoundedCornerShape(bottomStart = ItdamTheme.radius.xxl, bottomEnd = ItdamTheme.radius.xxl)
    Spacer(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(HeaderPanelHeight)
                .homeShadow(shape)
                .background(ItdamTheme.colors.bgSurface, shape),
    )
}

/** 『내가 먹는 약』과 끝난 약을 뺀 『n종류의 약』, 한 줄에 다 들어가지 않으면 아랫줄로 내림 */
@Composable
private fun ListTitle(medicationCount: Int) {
    FlowRow(
        modifier = Modifier.padding(horizontal = ItdamTheme.spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = TITLE,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "$medicationCount$COUNT_SUFFIX",
            style = ItdamTheme.typography.medium14,
            color = ItdamTheme.colors.textTertiary,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = ItdamTheme.typography.semiBold16,
        color = ItdamTheme.colors.textSecondary,
        modifier =
            Modifier
                .padding(horizontal = ItdamTheme.spacing.xl)
                .padding(top = ItdamTheme.spacing.sm)
                .semantics { heading() },
    )
}

/** 묶음 줄과 펼쳤을 때 그 아래의 약 목록 */
@Composable
private fun BundleItem(
    bundle: MedicationBundle,
    today: LocalDate,
    isExpanded: Boolean,
    actions: MedicationListActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        BundleRow(
            bundle = bundle,
            isExpanded = isExpanded,
            onToggle = { actions.onToggleExpanded(bundle.id) },
            onEdit = { actions.onEditBundle(bundle.id) },
        )
        if (isExpanded) {
            MedicationListBox(
                medications = bundle.medications.map { it.toInput().toDraft() },
                startDate = bundle.startDate,
                onEdit = { index -> actions.onEditMedication(bundle, bundle.medications[index].id) },
                endedLabel = { index -> ENDED_TEXT.takeIf { bundle.medications[index].isEndedOn(today, bundle.startDate) } },
            )
        }
    }
}

/** 묶음 줄, 이름 · 용법 칩과 복용 시작일, 줄을 누르면 펼치고 연필은 따로 눌림 */
@Composable
private fun BundleRow(
    bundle: MedicationBundle,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = ItdamTheme.colors
    val spacing = ItdamTheme.spacing
    val shape = RoundedCornerShape(ItdamTheme.radius.xxl)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .homeShadow(shape)
                .clip(shape)
                .background(colors.bgSurface)
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = if (isExpanded) EXPANDED_DESCRIPTION else COLLAPSED_DESCRIPTION }
                .padding(start = spacing.md, end = spacing.lg, top = spacing.sm, bottom = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(PillCircleSize).background(colors.bgSurfaceSubtle, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_pill_outline),
                contentDescription = null,
                tint = colors.iconSecondary,
                modifier = Modifier.size(PillIconSize),
            )
        }
        Column(
            modifier = Modifier.weight(1f).padding(start = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = bundle.name, style = ItdamTheme.typography.semiBold16, color = colors.textPrimary)
                bundle.summary.timings.forEach { SmallChip(text = it.text(), isAsNeeded = false) }
            }
            Text(text = bundle.startText(), style = ItdamTheme.typography.medium12, color = colors.textSecondary)
        }
        Box(
            modifier = Modifier.size(MinTouchSize).iconPressClickable(onClick = onEdit),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = "${bundle.name} $EDIT_DESCRIPTION",
                tint = EditIconColor,
                modifier = Modifier.size(EditIconSize),
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_expand),
            contentDescription = null,
            tint = colors.iconSecondary,
            modifier = Modifier.size(ExpandIconSize).rotate(if (isExpanded) HALF_TURN else 0f),
        )
    }
}

private const val TITLE = "내가 먹는 약"
private const val COUNT_SUFFIX = "종류의 약"
private const val EMPTY_TEXT = "등록한 약이 없어요"
private const val ADD = "약 추가하기"
private const val ADD_DESCRIPTION = "약 추가"
private const val EDIT_DESCRIPTION = "수정"
private const val EXPANDED_DESCRIPTION = "펼침"
private const val COLLAPSED_DESCRIPTION = "접힘"
private const val HEADER_KEY = "header"
private const val TITLE_KEY = "title"
private const val ENDED_KEY = "ended"
private const val HALF_TURN = 180f

// High fi 흰 머리 구역 132에서 상태 표시줄 47과 머리글 56을 뺀 값, 둥근 모서리 32가 들어가는 높이
private val HeaderPanelHeight = 32.dp
internal val PillCircleSize = 44.dp
private val PillIconSize = 24.dp
private val EditIconSize = 24.dp
private val ExpandIconSize = 20.dp

// High fi 약 줄의 연필 #A3A3A3, 맞는 색 역할이 없어 원색을 씀
private val EditIconColor = ItdamPalette.gray400

private const val LARGE_FONT_SCALE = 2f
private val PreviewToday = LocalDate(2026, 12, 22)

private val PreviewBundles =
    listOf(
        MedicationBundle(
            id = "cold",
            name = "감기약",
            startDate = LocalDate(2026, 12, 15),
            isNotificationEnabled = true,
            medications =
                listOf(
                    Medication("a", "가상약A정", "1정", setOf(MedicationTimeSlot.MORNING), MedicationTiming.AFTER_MEAL, days = 14),
                    Medication("b", "가상약B정", "1정", setOf(MedicationTimeSlot.MORNING), MedicationTiming.AFTER_MEAL, days = 3),
                ),
        ),
        MedicationBundle(
            id = "ended",
            name = "지난 약",
            startDate = LocalDate(2026, 11, 1),
            isNotificationEnabled = true,
            medications = listOf(Medication("c", "가상약C정", "1정", setOf(MedicationTimeSlot.DINNER), days = 7)),
        ),
    )

private val PreviewActions = MedicationListActions({}, {}, {}, {}, {}, {}, { _, _ -> })

@Composable
private fun MedicationListPreviewContent(bundles: List<MedicationBundle>) {
    ItdamTheme {
        MedicationListScreen(
            uiState =
                MedicationListUiState(
                    today = PreviewToday,
                    loadState = LoadState.Loaded,
                    bundles = bundles,
                    expandedBundleIds = setOf("cold"),
                ),
            actions = PreviewActions,
            toastHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview
@Composable
private fun MedicationListScreenPreview() {
    MedicationListPreviewContent(PreviewBundles)
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun MedicationListScreenLargeFontPreview() {
    MedicationListPreviewContent(PreviewBundles)
}

@Preview
@Composable
private fun MedicationListScreenEmptyPreview() {
    MedicationListPreviewContent(emptyList())
}
