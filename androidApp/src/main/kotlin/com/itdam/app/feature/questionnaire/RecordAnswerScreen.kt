package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonSize
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamCard
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogContent
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem

/** 01-07 ~ 01-10 화면마다 다른 글, [recordsLabel]은 기록 카드 위 이름표로 기록이 있을 때만 보여 줌 */
internal class RecordAnswerTexts(
    val stepTitle: String,
    val question: String,
    val addButton: String,
    val guide: String? = null,
    val recordsLabel: String? = null,
)

/** 01-07 ~ 01-10 화면마다 다른 기록 입력 칸, 아래 새 기록 칸과 펼친 카드에서 함께 씀 */
internal typealias RecordFields =
    @Composable (draft: RecordDraft, onDraftChange: (RecordDraft) -> Unit, onOpenPeriodPicker: () -> Unit) -> Unit

/** 01-07 ~ 01-10 기록 카드의 글, 제목 한 줄과 비워 둘 수 있는 둘째 줄 */
internal class RecordCardText(
    val title: (RecordDraft) -> String,
    val subtitle: (RecordDraft) -> String?,
)

/**
 * 01-07 ~ 01-10 공통 화면, 있나요 답과 기록 카드 목록, 새 기록 칸, [건너뛰기] · [다음으로] 표시
 * 연도 고르기 시트 · 삭제 확인 팝업 · 나가기 확인 팝업은 이 화면의 상태로 띄움
 */
@Composable
internal fun RecordAnswerScreen(
    viewModel: RecordAnswerViewModel<*>,
    editing: Boolean,
    texts: RecordAnswerTexts,
    cardText: RecordCardText,
    fields: RecordFields,
    onSaved: () -> Unit,
    onSkipped: (QuestionnaireItem?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.start(editing)
        viewModel.events.collect { event ->
            when (event) {
                RecordAnswerEvent.Saved -> onSaved()
                is RecordAnswerEvent.Skipped -> onSkipped(event.nextItem)
                RecordAnswerEvent.SaveFailed -> toastHostState.showSaveFailedToast()
            }
        }
    }
    BackHandler(onBack = requestBack)

    RecordAnswerScreen(
        uiState = uiState,
        actions =
            RecordAnswerActions(
                onBack = requestBack,
                onRetry = viewModel::load,
                onPresenceSelect = viewModel::selectPresence,
                onNewDraftChange = viewModel::changeNewDraft,
                onAdd = viewModel::addRecord,
                onStartEdit = viewModel::startEdit,
                onEditingDraftChange = viewModel::changeEditingDraft,
                onCancelEdit = viewModel::cancelEdit,
                onFinishEdit = viewModel::finishEdit,
                onDelete = viewModel::requestDelete,
                onOpenPeriodPicker = viewModel::openPeriodPicker,
                onSkip = viewModel::skip,
                onNext = viewModel::goNext,
            ),
        texts = texts,
        cardText = cardText,
        fields = fields,
        toastHostState = toastHostState,
        modifier = modifier,
    )

    if (uiState.periodTarget != null) {
        YearPickerSheet(
            years = uiState.years,
            selected = uiState.pickingPeriod,
            onSelect = viewModel::selectPeriod,
            onDismiss = viewModel::closePeriodPicker,
        )
    }
    if (uiState.deletingIndex != null) {
        RecordDeleteDialog(onDismiss = viewModel::dismissDelete, onDelete = viewModel::confirmDelete)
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

/** 01-07 ~ 01-10 화면에서 사용자가 누르는 일 묶음, 카드는 목록의 순서로 가름 */
internal class RecordAnswerActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onPresenceSelect: (PresenceAnswer) -> Unit,
    val onNewDraftChange: (RecordDraft) -> Unit,
    val onAdd: () -> Unit,
    val onStartEdit: (Int) -> Unit,
    val onEditingDraftChange: (RecordDraft) -> Unit,
    val onCancelEdit: () -> Unit,
    val onFinishEdit: () -> Unit,
    val onDelete: () -> Unit,
    val onOpenPeriodPicker: (PeriodTarget) -> Unit,
    val onSkip: () -> Unit,
    val onNext: () -> Unit,
)

/** 01-07 ~ 01-10 화면 Preview에서 쓰는 빈 동작 */
internal val PreviewRecordAnswerActions =
    RecordAnswerActions(
        onBack = {},
        onRetry = {},
        onPresenceSelect = {},
        onNewDraftChange = {},
        onAdd = {},
        onStartEdit = {},
        onEditingDraftChange = {},
        onCancelEdit = {},
        onFinishEdit = {},
        onDelete = {},
        onOpenPeriodPicker = {},
        onSkip = {},
        onNext = {},
    )

/** 01-07 ~ 01-10 공통 화면의 그리기 전용 부분, 각 화면의 Preview에서도 씀 */
@Composable
internal fun RecordAnswerScreen(
    uiState: RecordAnswerUiState,
    actions: RecordAnswerActions,
    texts: RecordAnswerTexts,
    cardText: RecordCardText,
    fields: RecordFields,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgCanvas,
        topBar = { ItdamTopBar(title = texts.stepTitle, onBack = actions.onBack) },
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
            LoadState.Loading -> {
                ItdamLoadingPlaceholder(modifier = contentModifier)
            }

            LoadState.LoadFailed -> {
                ItdamLoadError(onRetry = actions.onRetry, modifier = contentModifier)
            }

            LoadState.Loaded -> {
                RecordAnswerContent(
                    uiState = uiState,
                    actions = actions,
                    texts = texts,
                    cardText = cardText,
                    fields = fields,
                    modifier = contentModifier,
                )
            }
        }
    }
}

@Composable
private fun RecordAnswerContent(
    uiState: RecordAnswerUiState,
    actions: RecordAnswerActions,
    texts: RecordAnswerTexts,
    cardText: RecordCardText,
    fields: RecordFields,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        QuestionHeader(question = texts.question, guide = texts.guide)
        PresenceChoice(selected = uiState.presence, onSelect = actions.onPresenceSelect)
        if (uiState.presence != PresenceAnswer.YES) return@Column

        if (uiState.records.isNotEmpty()) {
            texts.recordsLabel?.let { Text(text = it, style = ItdamTheme.typography.semiBold14, color = ItdamTheme.colors.textPrimary) }
        }
        uiState.records.forEachIndexed { index, record ->
            val isEditing = uiState.editingIndex == index
            RecordCard(
                title = cardText.title(record),
                subtitle = cardText.subtitle(record),
                isEditing = isEditing,
                canStartEdit = uiState.canStartEdit,
                onStartEdit = { actions.onStartEdit(index) },
                onCancelEdit = actions.onCancelEdit,
            ) {
                fields(uiState.editingDraft, actions.onEditingDraftChange) { actions.onOpenPeriodPicker(PeriodTarget.EDITING) }
                EditButtons(
                    canFinish = uiState.editingDraft.isFilled,
                    onDelete = actions.onDelete,
                    onFinish = actions.onFinishEdit,
                )
            }
        }
        fields(uiState.newDraft, actions.onNewDraftChange) { actions.onOpenPeriodPicker(PeriodTarget.NEW) }
        ItdamButton(
            text = texts.addButton,
            onClick = actions.onAdd,
            type = ItdamButtonType.Secondary,
            enabled = uiState.newDraft.isFilled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * 저장한 기록 카드, 접힌 동안은 오른쪽 위 [수정하기], 펼친 동안은 [취소]와 [editContent] 표시
 * 다른 카드가 펼쳐져 있으면 [수정하기]를 끔 (2026-12-14 사용자 결정)
 */
@Composable
private fun RecordCard(
    title: String,
    subtitle: String?,
    isEditing: Boolean,
    canStartEdit: Boolean,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    editContent: @Composable () -> Unit,
) {
    ItdamCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            Column(modifier = Modifier.weight(FILL_REMAINING_WEIGHT)) {
                Text(text = title, style = ItdamTheme.typography.semiBold16, color = ItdamTheme.colors.textPrimary)
                subtitle?.let { Text(text = it, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary) }
            }
            ItdamButton(
                text = if (isEditing) CANCEL else EDIT,
                onClick = if (isEditing) onCancelEdit else onStartEdit,
                type = ItdamButtonType.Secondary,
                enabled = isEditing || canStartEdit,
                size = ItdamButtonSize.Small,
            )
        }
        if (isEditing) {
            Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) { editContent() }
        }
    }
}

/** 펼친 카드 아래의 [삭제하기] · [수정 완료], 꼭 적어야 하는 칸을 비우면 [수정 완료] 비활성 */
@Composable
private fun EditButtons(
    canFinish: Boolean,
    onDelete: () -> Unit,
    onFinish: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        ItdamButton(
            text = DELETE,
            onClick = onDelete,
            type = ItdamButtonType.Secondary,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
        )
        ItdamButton(text = FINISH_EDIT, onClick = onFinish, enabled = canFinish, modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
    }
}

/** 기록 삭제 확인 팝업, [삭제]를 누르면 카드가 사라지고 [취소]나 바깥은 팝업만 닫음 */
@Composable
private fun RecordDeleteDialog(
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    ItdamDialog(onDismiss = onDismiss, title = DELETE_DIALOG_TITLE) {
        DeleteDialogButtons(onCancel = onDismiss, onDelete = onDelete)
    }
}

@Composable
private fun RowScope.DeleteDialogButtons(
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    ItdamButton(
        text = CANCEL,
        onClick = onCancel,
        type = ItdamButtonType.Secondary,
        modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
    )
    ItdamButton(text = DELETE_CONFIRM, onClick = onDelete, modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
}

private const val EDIT = "수정하기"
private const val CANCEL = "취소"
private const val DELETE = "삭제하기"
private const val FINISH_EDIT = "수정 완료"
private const val DELETE_CONFIRM = "삭제"

// 임시 - 화면정의서 "팝업 문구는 확인 필요", 문구 확정되면 교체
private const val DELETE_DIALOG_TITLE = "이 기록을 삭제할까요?"

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_TITLE = "CT 조영제"
private const val PREVIEW_SUBTITLE = "어지러움"

@Composable
private fun RecordCardPreviewContent() {
    Column(
        modifier = Modifier.background(ItdamTheme.colors.bgCanvas).padding(ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        RecordCard(
            title = PREVIEW_TITLE,
            subtitle = PREVIEW_SUBTITLE,
            isEditing = true,
            canStartEdit = false,
            onStartEdit = {},
            onCancelEdit = {},
        ) {
            ItdamTextField(value = PREVIEW_TITLE, onValueChange = {}, modifier = Modifier.fillMaxWidth())
            ItdamTextField(value = PREVIEW_SUBTITLE, onValueChange = {}, modifier = Modifier.fillMaxWidth())
            EditButtons(canFinish = true, onDelete = {}, onFinish = {})
        }
        RecordCard(
            title = PREVIEW_TITLE,
            subtitle = null,
            isEditing = false,
            canStartEdit = false,
            onStartEdit = {},
            onCancelEdit = {},
        ) {}
        ItdamDialogContent(title = DELETE_DIALOG_TITLE, message = null) {
            DeleteDialogButtons(onCancel = {}, onDelete = {})
        }
    }
}

@Preview
@Composable
private fun RecordCardPreview() {
    ItdamTheme { RecordCardPreviewContent() }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun RecordCardLargeFontPreview() {
    ItdamTheme { RecordCardPreviewContent() }
}
