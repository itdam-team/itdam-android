package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.feature.medication.MedicationBundleCard
import com.itdam.app.feature.medication.MedicationRegisterFields
import com.itdam.app.feature.medication.PreviewMedicationBundle
import com.itdam.app.feature.medication.ResumeMedicationDialog
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-12 지금 먹는 약 4/4, [있어요]면 묶음 이름을 적고 사진으로 읽거나 [직접 등록]으로 04-05에서 약을 넣음
 * 저장한 약봉투는 카드로 쌓이고, 카드의 연필은 그 약봉투를 고치거나 지우는 04-05로 이동
 * [있어요]인데 등록한 약이 없으면 [다음으로]를 끄고 이유 한 줄 표시
 * 저장하지 않고 남은 새 약 등록이 있으면 열릴 때 "등록하던 약이 있어요" 팝업을 띄우고, 이어서 하면 [onResumeDraft]
 * [다음으로]는 처음이면 01-13 · 수정이면 01-04, [건너뛰기]는 01-04로 이동
 */
@Composable
internal fun CurrentMedicationScreen(
    onCapture: (bundleName: String) -> Unit,
    onEnterDirectly: (bundleName: String) -> Unit,
    onEditBundle: (bundleId: String) -> Unit,
    onResumeDraft: () -> Unit,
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
                CurrentMedicationEvent.Saved -> onSaved()

                CurrentMedicationEvent.Skipped -> onSkipped()

                // 토스트가 사라지기를 기다리면 다시 눌러 저장에 성공했을 때 이동이 늦어져 따로 띄움
                CurrentMedicationEvent.SaveFailed -> launch { toastHostState.showSaveFailedToast() }
            }
        }
    }
    val isLoaded = uiState.loadState == LoadState.Loaded
    LaunchedEffect(viewModel, isLoaded) { if (isLoaded) viewModel.checkDraft() }
    BackHandler(onBack = requestBack)

    CurrentMedicationScreen(
        uiState = uiState,
        actions =
            CurrentMedicationActions(
                onBack = requestBack,
                onRetry = viewModel::load,
                onPresenceSelect = viewModel::selectPresence,
                onBundleNameChange = viewModel::changeBundleName,
                onCapture = { onCapture(uiState.bundleName.trim()) },
                onEnterDirectly = { onEnterDirectly(uiState.bundleName.trim()) },
                onEditBundle = { bundleId -> if (!uiState.isSaving) onEditBundle(bundleId) },
                onSkip = viewModel::skip,
                onNext = viewModel::goNext,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    if (uiState.isClearDialogOpen) {
        DeleteConfirmDialog(
            title = CLEAR_BUNDLES_TITLE,
            onDismiss = viewModel::dismissClearBundles,
            onDelete = viewModel::confirmClearBundles,
        )
    }
    if (uiState.isResumeDialogOpen) {
        ResumeMedicationDialog(
            onStartNew = viewModel::startNew,
            onResume = {
                viewModel.dismissResumeDialog()
                onResumeDraft()
            },
            onDismiss = viewModel::dismissResumeDialog,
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
    val onBundleNameChange: (String) -> Unit,
    val onCapture: () -> Unit,
    val onEnterDirectly: () -> Unit,
    val onEditBundle: (String) -> Unit,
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
        // 키보드가 떠도 머리글과 아래 버튼이 보이도록 키보드 위 자리만 씀
        modifier = modifier.imePadding(),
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
            LoadState.Loading -> QuestionSkeleton(modifier = contentModifier)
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
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(start = spacing.xl, top = spacing.xl, end = spacing.xl, bottom = spacing.lg),
    ) {
        QuestionHeader(question = QUESTION)
        Spacer(modifier = Modifier.height(spacing.xl))
        PresenceChoice(selected = uiState.presence, onSelect = actions.onPresenceSelect)
        if (uiState.presence != PresenceAnswer.YES) return@Column

        Spacer(modifier = Modifier.height(spacing.xl))
        HorizontalDivider(thickness = BorderWidth, color = DividerColor)
        Spacer(modifier = Modifier.height(spacing.xl))
        val endedBundleIds = uiState.endedBundleIds
        Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
            MedicationRegisterFields(
                bundleName = uiState.bundleName,
                canRegister = uiState.canRegister,
                isSaving = uiState.isSaving,
                onBundleNameChange = actions.onBundleNameChange,
                onCapture = actions.onCapture,
                onEnterDirectly = actions.onEnterDirectly,
            )
            uiState.bundles.forEach { bundle ->
                MedicationBundleCard(
                    bundle = bundle,
                    onEdit = { actions.onEditBundle(bundle.id) },
                    isEnded = bundle.id in endedBundleIds,
                )
            }
        }
    }
}

private const val QUESTION = "지금 먹는 약이 있나요?"
private const val CLEAR_BUNDLES_TITLE = "등록한 약을 지울까요?"

// High fi 구분선 #EEEEEE, 맞는 색 역할이 없어 원색을 씀
private val DividerColor = ItdamPalette.gray200

private const val LARGE_FONT_SCALE = 2f

private val PreviewUiState =
    CurrentMedicationUiState(
        loadState = LoadState.Loaded,
        presence = PresenceAnswer.YES,
        bundles = listOf(PreviewMedicationBundle),
    )

private val PreviewActions =
    CurrentMedicationActions(
        onBack = {},
        onRetry = {},
        onPresenceSelect = {},
        onBundleNameChange = {},
        onCapture = {},
        onEnterDirectly = {},
        onEditBundle = {},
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
