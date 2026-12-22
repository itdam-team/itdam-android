package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonSize
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamInfoTag
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-12 지금 먹는 약 4/4, [있어요]면 등록한 약 묶음을 보여 주고 펼쳐서 약 목록 확인 · 삭제
 * [약 추가하기]는 04-04, [약 내용 수정]은 04-05로 이동하고 마치면 이 화면으로 돌아옴
 * [있어요]인데 등록한 약이 없으면 [다음으로]를 끄고 이유 한 줄 표시
 * [다음으로]는 처음이면 01-13 · 수정이면 01-04, [건너뛰기]는 01-04로 이동
 */
@Composable
internal fun CurrentMedicationScreen(
    onGoToRegister: () -> Unit,
    onGoToConfirm: (bundleId: String) -> Unit,
    onSaved: () -> Unit,
    onSkipped: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CurrentMedicationViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                CurrentMedicationEvent.GoToRegister -> onGoToRegister()
                is CurrentMedicationEvent.GoToConfirm -> onGoToConfirm(event.bundleId)
                CurrentMedicationEvent.Saved -> onSaved()
                CurrentMedicationEvent.Skipped -> onSkipped()
                CurrentMedicationEvent.SaveFailed -> toastHostState.showSaveFailedToast()
            }
        }
    }
    // 약 등록 · 수정 화면에서 돌아오면 묶음 목록을 다시 불러옴
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshBundles()
        onPauseOrDispose {}
    }
    BackHandler(onBack = requestBack)

    CurrentMedicationScreen(
        uiState = uiState,
        actions =
            CurrentMedicationActions(
                onBack = requestBack,
                onRetry = viewModel::load,
                onPresenceSelect = viewModel::selectPresence,
                onToggleExpanded = viewModel::toggleExpanded,
                onDelete = viewModel::requestDeleteBundle,
                onEdit = viewModel::editBundle,
                onAdd = viewModel::addBundle,
                onSkip = viewModel::skip,
                onNext = viewModel::goNext,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    if (uiState.deletingBundleId != null) {
        DeleteConfirmDialog(
            title = DELETE_BUNDLE_TITLE,
            onDismiss = viewModel::dismissDeleteBundle,
            onDelete = viewModel::confirmDeleteBundle,
        )
    }
    if (uiState.clearingPresence != null) {
        DeleteConfirmDialog(
            title = CLEAR_BUNDLES_TITLE,
            onDismiss = viewModel::dismissClearBundles,
            onDelete = viewModel::confirmClearBundles,
        )
    }
    if (uiState.isLeaveDialogOpen) {
        ItdamUnsavedChangesDialog(
            onDismiss = viewModel::dismissLeaveDialog,
            onLeave = {
                viewModel.dismissLeaveDialog()
                onBack()
            },
        )
    }
}

/** 01-12 화면에서 사용자가 누르는 일 묶음, 묶음은 id로 가름 */
private class CurrentMedicationActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onPresenceSelect: (PresenceAnswer) -> Unit,
    val onToggleExpanded: (String) -> Unit,
    val onDelete: (String) -> Unit,
    val onEdit: (String) -> Unit,
    val onAdd: () -> Unit,
    val onSkip: () -> Unit,
    val onNext: () -> Unit,
)

@Composable
private fun CurrentMedicationScreen(
    uiState: CurrentMedicationUiState,
    actions: CurrentMedicationActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = QuestionnaireItem.CURRENT_MEDICATION.stepTitle, onBack = actions.onBack) },
        bottomBar = {
            QuestionnaireBottomButtons(
                onSkip = actions.onSkip,
                onNext = actions.onNext,
                nextEnabled = uiState.canGoNext,
                skipEnabled = uiState.loadState == LoadState.Loaded && !uiState.isSaving,
                blockedReason = uiState.blockedReason,
            )
        },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState.loadState) {
            LoadState.Loading -> ItdamLoadingPlaceholder(modifier = contentModifier)
            LoadState.LoadFailed -> ItdamLoadError(onRetry = actions.onRetry, modifier = contentModifier)
            LoadState.Loaded -> CurrentMedicationContent(uiState = uiState, actions = actions, modifier = contentModifier)
        }
    }
}

@Composable
private fun CurrentMedicationContent(
    uiState: CurrentMedicationUiState,
    actions: CurrentMedicationActions,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    // 등록된 약 부분은 High fi 그림이 없어 01-07 ~ 01-10 기록 화면과 같은 틀로 놓음
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(start = spacing.xl, top = spacing.xl, end = spacing.xl, bottom = spacing.lg),
    ) {
        QuestionHeader(question = QUESTION)
        Spacer(modifier = Modifier.height(spacing.xl))
        PresenceChoice(selected = uiState.presence, onSelect = actions.onPresenceSelect, options = CurrentMedicationOptions)
        if (uiState.presence != PresenceAnswer.YES) return@Column

        Spacer(modifier = Modifier.height(spacing.xl))
        HorizontalDivider(thickness = BorderWidth, color = DividerColor)
        Spacer(modifier = Modifier.height(spacing.xl))
        Text(text = BUNDLES_LABEL, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
        Spacer(modifier = Modifier.height(spacing.xl))
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xl)) {
            uiState.bundles.forEach { bundle ->
                BundleCard(
                    bundle = bundle,
                    expanded = bundle.id in uiState.expandedBundleIds,
                    actions = actions,
                )
            }
            // 다른 화면으로 넘어가는 유일한 할 일이라 기록 화면의 작은 [+ 추가하기] 대신 가로 꽉 찬 버튼
            ItdamButton(
                text = ADD_BUNDLE,
                onClick = actions.onAdd,
                type = ItdamButtonType.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * 약 묶음 카드, 이름 아래 약 개수 · 알림 여부를 회색 정보 태그로, 펼친 동안은 구분선 아래 약 목록과 [삭제하기] · [약 내용 수정] 표시
 * 테두리와 글자는 기록 카드와 같은 틀, 버튼은 화면정의서 그대로
 */
@Composable
private fun BundleCard(
    bundle: MedicationBundle,
    expanded: Boolean,
    actions: CurrentMedicationActions,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.bgSurface, shape)
                .border(BorderWidth, colors.borderDefault, shape)
                .padding(ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            Text(
                text = bundle.name,
                style = ItdamTheme.typography.medium16,
                color = colors.textPrimary,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            ItdamButton(
                text = if (expanded) COLLAPSE else EXPAND,
                onClick = { actions.onToggleExpanded(bundle.id) },
                type = ItdamButtonType.Secondary,
                size = ItdamButtonSize.Small,
            )
        }
        ItdamInfoTag(text = bundle.summary)
        if (expanded) {
            HorizontalDivider(thickness = BorderWidth, color = DividerColor)
            bundle.medications.forEach { medication ->
                Text(text = medication.line, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
                ItdamButton(
                    text = DELETE_BUNDLE,
                    onClick = { actions.onDelete(bundle.id) },
                    type = ItdamButtonType.Secondary,
                    modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
                )
                ItdamButton(text = EDIT_BUNDLE, onClick = { actions.onEdit(bundle.id) }, modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
            }
        }
    }
}

/** 묶음 이름 아래 한 줄, 예: "약 2개 · 알림 받음" */
private val MedicationBundle.summary: String
    get() = "약 ${medications.size}개 · ${if (isNotificationEnabled) NOTIFICATION_ON else NOTIFICATION_OFF}"

/** 펼친 묶음의 약 한 줄, 예: "· 가상약A정 · 1정씩 · 3회 · 7일분", 투약일수가 없으면 "계속 먹어요" · 필요할 때 먹는 약은 "필요할 때" */
private val Medication.line: String
    get() {
        val times = timesPerDay ?: return "· $name · ${dose}씩 · $AS_NEEDED"
        val daysText = days?.let { "${it}일분" } ?: CONTINUOUS
        return "· $name · ${dose}씩 · ${times}회 · $daysText"
    }

private const val QUESTION = "지금 먹는 약이 있나요?"
private const val BUNDLES_LABEL = "등록된 약"
private const val EXPAND = "수정하기"
private const val COLLAPSE = "접기"
private const val DELETE_BUNDLE = "삭제하기"
private const val EDIT_BUNDLE = "약 내용 수정"
private const val ADD_BUNDLE = "약 추가하기"
private const val NOTIFICATION_ON = "알림 받음"
private const val CONTINUOUS = "계속 먹어요"
private const val AS_NEEDED = "필요할 때"
private const val CLEAR_BUNDLES_TITLE = "등록한 약을 지울까요?"

// 임시 - 그림에 알림을 끈 묶음의 표기 없음, 문구 확정되면 교체
private const val NOTIFICATION_OFF = "알림 안 받음"

// 임시 - 화면정의서 "팝업 문구는 확인 필요", 문구 확정되면 교체
private const val DELETE_BUNDLE_TITLE = "이 약 묶음을 삭제할까요?"

// High fi 구분선 #EEEEEE, 맞는 색 역할이 없어 원색을 씀
private val DividerColor = ItdamPalette.gray200

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_BUNDLE_ID = "preview-bundle"
private const val PREVIEW_BUNDLE_NAME = "감기약"
private const val PREVIEW_MEDICATION_NAME = "가상약A정"
private const val PREVIEW_DOSE = "1정"
private const val PREVIEW_DAYS = 7

private val PreviewUiState =
    CurrentMedicationUiState(
        loadState = LoadState.Loaded,
        presence = PresenceAnswer.YES,
        bundles =
            listOf(
                MedicationBundle(
                    id = PREVIEW_BUNDLE_ID,
                    name = PREVIEW_BUNDLE_NAME,
                    startDate = LocalDate(year = 2026, month = 11, day = 20),
                    isNotificationEnabled = true,
                    medications =
                        listOf(
                            Medication(
                                id = "a",
                                name = PREVIEW_MEDICATION_NAME,
                                dose = PREVIEW_DOSE,
                                timeSlots = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.DINNER),
                                days = PREVIEW_DAYS,
                            ),
                            Medication(
                                id = "b",
                                name = PREVIEW_MEDICATION_NAME,
                                dose = PREVIEW_DOSE,
                                timeSlots = setOf(MedicationTimeSlot.MORNING),
                            ),
                        ),
                ),
            ),
        expandedBundleIds = setOf(PREVIEW_BUNDLE_ID),
    )

private val PreviewActions =
    CurrentMedicationActions(
        onBack = {},
        onRetry = {},
        onPresenceSelect = {},
        onToggleExpanded = {},
        onDelete = {},
        onEdit = {},
        onAdd = {},
        onSkip = {},
        onNext = {},
    )

@Preview
@Composable
private fun CurrentMedicationScreenPreview() {
    ItdamTheme {
        CurrentMedicationScreen(uiState = PreviewUiState, actions = PreviewActions, toastHostState = SnackbarHostState())
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun CurrentMedicationScreenLargeFontPreview() {
    ItdamTheme {
        CurrentMedicationScreen(uiState = PreviewUiState, actions = PreviewActions, toastHostState = SnackbarHostState())
    }
}
