package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-05 진단받은 병 1/4, [있어요]면 구분선 아래 병 칩을 여러 개 고르고 [+]로 직접 적어 넣음
 * [다음으로]는 [있어요]면 01-06, [없어요]면 처음은 01-13 · 수정은 01-04로 이동
 * [건너뛰기]는 완료 화면 없이 뒤 번호의 미응답 항목으로, 없으면 01-04로 이동
 */
@Composable
internal fun DiagnosedDiseaseScreen(
    onGoToRecords: () -> Unit,
    onFinished: () -> Unit,
    onSkipped: (QuestionnaireItem?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiagnosedDiseaseViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.start()
        viewModel.events.collect { event ->
            when (event) {
                DiagnosedDiseaseEvent.GoToRecords -> onGoToRecords()

                DiagnosedDiseaseEvent.Finished -> onFinished()

                is DiagnosedDiseaseEvent.Skipped -> onSkipped(event.nextItem)

                // 토스트가 사라지기를 기다리면 다시 눌러 저장에 성공했을 때 이동이 늦어져 따로 띄움
                DiagnosedDiseaseEvent.SaveFailed -> launch { toastHostState.showSaveFailedToast() }
            }
        }
    }
    BackHandler(onBack = requestBack)

    DiagnosedDiseaseScreen(
        uiState = uiState,
        actions =
            DiagnosedDiseaseActions(
                onBack = requestBack,
                onRetry = viewModel::load,
                onPresenceSelect = viewModel::selectPresence,
                onDiseaseToggle = viewModel::toggleDisease,
                onOpenAddSheet = viewModel::openAddSheet,
                onSkip = viewModel::skip,
                onNext = viewModel::goNext,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    if (uiState.isAddSheetOpen) {
        AddDiseaseSheet(
            name = uiState.newDiseaseName,
            canAdd = uiState.canAddDisease,
            onNameChange = viewModel::changeNewDiseaseName,
            onAdd = viewModel::addDisease,
            onDismiss = viewModel::closeAddSheet,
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

/** 01-05 화면에서 사용자가 누르는 일 묶음 */
private class DiagnosedDiseaseActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onPresenceSelect: (PresenceAnswer) -> Unit,
    val onDiseaseToggle: (String) -> Unit,
    val onOpenAddSheet: () -> Unit,
    val onSkip: () -> Unit,
    val onNext: () -> Unit,
)

@Composable
private fun DiagnosedDiseaseScreen(
    uiState: DiagnosedDiseaseUiState,
    actions: DiagnosedDiseaseActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = QuestionnaireItem.DIAGNOSED_DISEASE.stepTitle, onBack = actions.onBack) },
        bottomBar = {
            QuestionnaireBottomButtons(
                onSkip = actions.onSkip,
                onNext = actions.onNext,
                nextEnabled = uiState.canGoNext,
                skipEnabled = uiState.loadState == LoadState.Loaded && !uiState.isSaving,
            )
        },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState.loadState) {
            LoadState.Loading -> QuestionSkeleton(modifier = contentModifier, hasGuide = true)
            LoadState.LoadFailed -> ItdamLoadError(onRetry = actions.onRetry, modifier = contentModifier)
            LoadState.Loaded -> DiagnosedDiseaseContent(uiState = uiState, actions = actions, modifier = contentModifier)
        }
    }
}

@Composable
private fun DiagnosedDiseaseContent(
    uiState: DiagnosedDiseaseUiState,
    actions: DiagnosedDiseaseActions,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                // High fi 머리글 아래 19를 xl로 맞춤
                .padding(start = spacing.xl, top = spacing.xl, end = spacing.xl, bottom = spacing.lg),
    ) {
        QuestionHeader(question = QUESTION)
        // High fi 질문과 안내 글 사이 31을 xl + md로 맞춤
        Spacer(modifier = Modifier.height(spacing.xl + spacing.md))
        Text(text = QUESTION_GUIDE, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
        Spacer(modifier = Modifier.height(spacing.md))
        PresenceChoice(selected = uiState.answer.presence, onSelect = actions.onPresenceSelect)
        if (uiState.answer.presence == PresenceAnswer.YES) {
            // High fi 선택 버튼과 구분선 사이 25를 xl + xs로 맞춤
            Spacer(modifier = Modifier.height(spacing.xl + spacing.xs))
            HorizontalDivider(thickness = BorderWidth, color = DividerColor)
            Spacer(modifier = Modifier.height(spacing.xl))
            DiseaseChips(
                options = uiState.diseaseOptions,
                selected = uiState.answer.selectedDiseases,
                onToggle = actions.onDiseaseToggle,
                onAdd = actions.onOpenAddSheet,
            )
        }
    }
}

@Composable
private fun DiseaseChips(
    options: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val spacing = ItdamTheme.spacing
    // High fi 묶음 이름의 ∨ 아이콘은 동작이 정해지지 않아 빼고 이름표만 둠
    Column {
        Text(text = DISEASE_LABEL, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
        Spacer(modifier = Modifier.height(spacing.md))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            options.forEach { name ->
                ItdamChip(text = name, selected = name in selected, onClick = { onToggle(name) })
            }
            ItdamChip(
                text = ADD_CHIP,
                onClick = onAdd,
                modifier = Modifier.semantics { contentDescription = ADD_CHIP_DESCRIPTION },
            )
        }
        // High fi 칩과 안내 글 사이 25를 xl + xs로 맞춤
        Spacer(modifier = Modifier.height(spacing.xl + spacing.xs))
        Text(text = ADD_GUIDE, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
    }
}

/** 01-05 [6] 병명 직접 입력 시트, 비워 두면 [추가하기] 비활성 */
@Composable
private fun AddDiseaseSheet(
    name: String,
    canAdd: Boolean,
    onNameChange: (String) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    ItdamBottomSheet(onDismiss = onDismiss, title = ADD_SHEET_TITLE) {
        AddDiseaseSheetContent(name = name, canAdd = canAdd, onNameChange = onNameChange, onAdd = onAdd)
    }
}

// 시트 안쪽 내용, Preview에서도 시트 창 없이 그려 보려고 따로 둠
@Composable
private fun AddDiseaseSheetContent(
    name: String,
    canAdd: Boolean,
    onNameChange: (String) -> Unit,
    onAdd: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
        ItdamTextField(
            value = name,
            onValueChange = onNameChange,
            placeholder = ADD_SHEET_PLACEHOLDER,
            modifier = Modifier.fillMaxWidth(),
        )
        ItdamButton(text = ADD_SHEET_BUTTON, onClick = onAdd, enabled = canAdd, modifier = Modifier.fillMaxWidth())
    }
}

// 임시 - 화면정의서 예시 문구, 질문 아래 문구 확정되면 교체
private const val QUESTION = "진단받은 병이 있나요?"
private const val QUESTION_GUIDE = "예전에 진단받았던 병도 포함해 주세요."
private const val DISEASE_LABEL = "진단받은 병명 (복수선택)"
private const val ADD_CHIP = "+"
private const val ADD_CHIP_DESCRIPTION = "병명 직접 입력"
private const val ADD_GUIDE = "[+] 버튼 눌러 병명 직접 입력하기"

// 임시 - 화면정의서 "확인 필요", 시트 제목과 버튼 문구 확정되면 교체
private const val ADD_SHEET_TITLE = "병명 직접 입력"
private const val ADD_SHEET_PLACEHOLDER = "병명을 적어 주세요"
private const val ADD_SHEET_BUTTON = "추가하기"

// High fi 구분선 #EEEEEE, 맞는 색 역할이 없어 원색을 씀
private val DividerColor = ItdamPalette.gray200

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_CUSTOM_DISEASE = "가상질환"
private val PreviewPresetDiseases = listOf("고혈압", "당뇨병", "이상지질혈증", "심부전", "심근경색")

private val PreviewUiState =
    DiagnosedDiseaseUiState(
        loadState = LoadState.Loaded,
        presetDiseases = PreviewPresetDiseases,
        answer =
            DiagnosedDiseaseAnswer(
                presence = PresenceAnswer.YES,
                customDiseases = listOf(PREVIEW_CUSTOM_DISEASE),
                selectedDiseases = setOf(PreviewPresetDiseases.first(), PREVIEW_CUSTOM_DISEASE),
            ),
    )

private val PreviewActions =
    DiagnosedDiseaseActions(
        onBack = {},
        onRetry = {},
        onPresenceSelect = {},
        onDiseaseToggle = {},
        onOpenAddSheet = {},
        onSkip = {},
        onNext = {},
    )

@Preview
@Composable
private fun DiagnosedDiseaseScreenPreview() {
    ItdamTheme {
        DiagnosedDiseaseScreen(uiState = PreviewUiState, actions = PreviewActions, toastHostState = SnackbarHostState())
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun DiagnosedDiseaseScreenLargeFontPreview() {
    ItdamTheme {
        DiagnosedDiseaseScreen(uiState = PreviewUiState, actions = PreviewActions, toastHostState = SnackbarHostState())
    }
}

@Preview
@Composable
private fun AddDiseaseSheetPreview() {
    ItdamTheme {
        AddDiseaseSheetContent(name = PREVIEW_CUSTOM_DISEASE, canAdd = true, onNameChange = {}, onAdd = {})
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun AddDiseaseSheetLargeFontPreview() {
    ItdamTheme {
        AddDiseaseSheetContent(name = PREVIEW_CUSTOM_DISEASE, canAdd = true, onNameChange = {}, onAdd = {})
    }
}
