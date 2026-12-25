package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamAddButton
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamDialogContent
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamRecordCard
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

/**
 * 01-07 ~ 01-10 화면마다 다른 글
 * [guide]는 질문 아래 작은 글, [sectionLabel]은 [있어요]를 고르면 구분선 아래에 보이는 입력 묶음 이름 (High fi 기준)
 * [periodTitle]은 시기 칸을 눌러 여는 01-11 시트의 제목, 시기 칸이 없는 화면은 비워 둠
 */
internal class RecordAnswerTexts(
    val stepTitle: String,
    val question: String,
    val sectionLabel: String,
    val guide: String? = null,
    val periodTitle: String = "",
)

/** 01-07 ~ 01-10 화면마다 다른 기록 입력 칸, 아래 새 기록 칸과 펼친 카드에서 함께 씀 */
internal typealias RecordFields =
    @Composable (draft: RecordDraft, onDraftChange: (RecordDraft) -> Unit, onOpenPeriodPicker: () -> Unit) -> Unit

/** 01-07 ~ 01-10 기록 카드의 글, 제목 한 줄과 아래 회색 정보 태그들 (비워 둔 칸은 태그 없음) */
internal class RecordCardText(
    val title: (RecordDraft) -> String,
    val tags: (RecordDraft) -> List<String>,
)

/**
 * 01-07 ~ 01-10 공통 화면, 있나요 답과 기록 카드 목록, 새 기록 칸, [건너뛰기] · [다음으로] 표시
 * 연도 고르기 시트 · 삭제 확인 팝업 · 나가기 확인 팝업은 이 화면의 상태로 띄움
 */
@Composable
internal fun RecordAnswerScreen(
    viewModel: RecordAnswerViewModel<*>,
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
        viewModel.start()
        viewModel.events.collect { event ->
            when (event) {
                RecordAnswerEvent.Saved -> onSaved()

                is RecordAnswerEvent.Skipped -> onSkipped(event.nextItem)

                // 토스트가 사라지기를 기다리면 다시 눌러 저장에 성공했을 때 이동이 늦어져 따로 띄움
                RecordAnswerEvent.SaveFailed -> launch { toastHostState.showSaveFailedToast() }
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
            title = texts.periodTitle,
            years = uiState.years,
            selected = uiState.pickingPeriod,
            onSelect = viewModel::selectPeriod,
            onDismiss = viewModel::closePeriodPicker,
        )
    }
    if (uiState.deletingIndex != null) {
        DeleteConfirmDialog(title = DELETE_DIALOG_TITLE, onDismiss = viewModel::dismissDelete, onDelete = viewModel::confirmDelete)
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
        // 키보드가 떠도 머리글과 아래 버튼이 보이도록 키보드 위 자리만 씀
        modifier = modifier.imePadding(),
        containerColor = ItdamTheme.colors.bgSurface,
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
    val spacing = ItdamTheme.spacing
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                // High fi 머리글 아래 19를 xl로 맞춤
                .padding(start = spacing.xl, top = spacing.xl, end = spacing.xl, bottom = spacing.lg),
    ) {
        QuestionHeader(question = texts.question)
        texts.guide?.let {
            // High fi 질문과 작은 글 사이 31을 xl + md로 맞춤
            Spacer(modifier = Modifier.height(spacing.xl + spacing.md))
            Text(text = it, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
            Spacer(modifier = Modifier.height(spacing.md))
        } ?: Spacer(modifier = Modifier.height(spacing.xl))
        PresenceChoice(selected = uiState.presence, onSelect = actions.onPresenceSelect)
        if (uiState.presence != PresenceAnswer.YES) return@Column

        // High fi 선택 버튼과 구분선 사이는 작은 글이 있으면 25, 없으면 19
        Spacer(modifier = Modifier.height(if (texts.guide != null) spacing.xl + spacing.xs else spacing.xl))
        HorizontalDivider(thickness = BorderWidth, color = DividerColor)
        Spacer(modifier = Modifier.height(spacing.xl))
        // High fi 묶음 이름의 ∨ 아이콘은 동작이 정해지지 않아 빼고 이름표만 둠
        Text(text = texts.sectionLabel, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
        Spacer(modifier = Modifier.height(spacing.xl))
        RecordSection(uiState = uiState, actions = actions, cardText = cardText, fields = fields)
    }
}

/** 묶음 이름 아래의 기록 카드들, 새 기록 입력 칸, [추가하기] */
@Composable
private fun RecordSection(
    uiState: RecordAnswerUiState,
    actions: RecordAnswerActions,
    cardText: RecordCardText,
    fields: RecordFields,
) {
    // High fi 카드와 입력 칸 사이 18 ~ 21을 xl로 맞춤
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl)) {
        uiState.records.forEachIndexed { index, record ->
            if (uiState.editingIndex == index) {
                EditingRecordCard(title = cardText.title(record), onCancelEdit = actions.onCancelEdit) {
                    fields(uiState.editingDraft, actions.onEditingDraftChange) { actions.onOpenPeriodPicker(PeriodTarget.EDITING) }
                    EditButtons(
                        canFinish = uiState.editingDraft.isFilled,
                        onDelete = actions.onDelete,
                        onFinish = actions.onFinishEdit,
                    )
                }
            } else {
                // 다른 카드를 고치는 동안은 연필을 숨김, 카드 부품에 꺼진 모양이 없어서임
                ItdamRecordCard(
                    title = cardText.title(record),
                    tags = cardText.tags(record),
                    onEdit = { actions.onStartEdit(index) }.takeIf { uiState.canStartEdit },
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
            fields(uiState.newDraft, actions.onNewDraftChange) { actions.onOpenPeriodPicker(PeriodTarget.NEW) }
            ItdamAddButton(
                text = ADD,
                onClick = actions.onAdd,
                enabled = uiState.newDraft.isFilled,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

/**
 * 연필을 눌러 펼친 기록 카드, 기록 카드와 같은 테두리에 연필 자리는 [취소], 아래에 [editContent] 표시
 * High fi에 그림 없음
 */
@Composable
private fun EditingRecordCard(
    title: String,
    onCancelEdit: () -> Unit,
    editContent: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(ItdamTheme.colors.bgSurface, shape)
                .border(BorderWidth, ItdamTheme.colors.borderDefault, shape)
                .padding(ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            Text(
                text = title,
                style = ItdamTheme.typography.medium16,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            Text(
                text = CANCEL,
                style = ItdamTheme.typography.medium14,
                color = ItdamTheme.colors.textTertiary,
                modifier =
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button, onClick = onCancelEdit),
            )
        }
        editContent()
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

private const val ADD = "추가하기"
private const val CANCEL = "취소"
private const val DELETE = "삭제하기"
private const val FINISH_EDIT = "수정 완료"

// 임시 - 화면정의서 "팝업 문구는 확인 필요", 문구 확정되면 교체
private const val DELETE_DIALOG_TITLE = "이 기록을 삭제할까요?"

// High fi 구분선 #EEEEEE, 맞는 색 역할이 없어 원색을 씀
private val DividerColor = ItdamPalette.gray200

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_TITLE = "CT 조영제"
private const val PREVIEW_SUBTITLE = "어지러움"

@Composable
private fun RecordCardPreviewContent() {
    Column(
        modifier = Modifier.background(ItdamTheme.colors.bgSurface).padding(ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        EditingRecordCard(title = PREVIEW_TITLE, onCancelEdit = {}) {
            ItdamTextField(value = PREVIEW_TITLE, onValueChange = {}, modifier = Modifier.fillMaxWidth())
            ItdamTextField(value = PREVIEW_SUBTITLE, onValueChange = {}, modifier = Modifier.fillMaxWidth())
            EditButtons(canFinish = true, onDelete = {}, onFinish = {})
        }
        ItdamRecordCard(title = PREVIEW_TITLE, tags = listOf(PREVIEW_SUBTITLE), onEdit = {})
        ItdamDialogContent(title = DELETE_DIALOG_TITLE, message = null) {
            DeleteConfirmButtons(onCancel = {}, onDelete = {})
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
