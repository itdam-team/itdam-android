package com.itdam.app.feature.medication

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamChoiceGroup
import com.itdam.app.designsystem.component.ItdamDateField
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogButtons
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.rule.MedicationBundleSaveBlock
import com.itdam.app.domain.rule.MedicationDraft
import com.itdam.app.domain.rule.toDraft
import com.itdam.app.feature.draft.DraftRestoredNotice
import com.itdam.app.feature.questionnaire.DeleteConfirmDialog
import com.itdam.app.feature.questionnaire.LoadState
import com.itdam.app.feature.settings.PhoneNotificationGuide
import com.itdam.app.feature.settings.rememberIsNotificationAllowed
import com.itdam.app.feature.visit.VisitDateSheet
import com.itdam.app.platform.NotificationPermission
import com.itdam.app.platform.rememberNotificationPermissionRequest
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * 04-05 약봉투 내용이 맞나요?, 빈 목록에 약을 하나씩 넣거나 저장된 약봉투를 고쳐 묶음 전체를 한 번에 저장
 * [bundleName]은 04-04나 01-12에서 적은 묶음 이름, [editingBundleId]가 있으면 그 약봉투를 고치는 상태
 * [resumesDraft]면 04-04 · 01-12의 [이어서 등록]이나 홈에서 와 적던 내용을 이어서 채움
 * [envelope]이 있으면 사진에서 읽은 약이 채워진 상태이고, [다시 촬영하기]는 [onRetake]
 * 저장하면 저장된 묶음으로 [onSaved], 약봉투를 지우면 [onDeleted]
 * [뒤로]와 시스템 뒤로 가기는 저장하지 않은 입력이 있으면 "저장하지 않고 나갈까요?" 팝업을 띄움
 */
@Composable
internal fun MedicationConfirmScreen(
    bundleName: String?,
    editingBundleId: String?,
    onSaved: (MedicationBundle) -> Unit,
    onDeleted: (bundleId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    envelope: CapturedEnvelope? = null,
    resumesDraft: Boolean = false,
    onRetake: () -> Unit = {},
    viewModel: MedicationConfirmViewModel = koinViewModel { parametersOf(bundleName, editingBundleId, envelope, resumesDraft) },
    notificationPermission: NotificationPermission = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    var isAskingPermission by rememberSaveable { mutableStateOf(false) }
    val requestPermission = rememberNotificationPermissionRequest(notificationPermission) { isAskingPermission = false }
    val isAllowedOnPhone = rememberIsNotificationAllowed()
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is MedicationConfirmEvent.Saved -> onSaved(event.bundle)

                is MedicationConfirmEvent.Deleted -> onDeleted(event.bundleId)

                MedicationConfirmEvent.NothingToResume -> onBack()

                // 토스트가 사라지기를 기다리면 다시 눌러 저장에 성공했을 때 이동이 늦어져 따로 띄움
                MedicationConfirmEvent.SaveFailed -> launch { toastHostState.showSaveFailedToast() }
            }
        }
    }
    BackHandler(onBack = requestBack)

    MedicationConfirmScreen(
        uiState = uiState,
        actions =
            MedicationConfirmActions(
                onBack = requestBack,
                onRetryLoad = viewModel::load,
                onBundleNameChange = viewModel::changeBundleName,
                onOpenCalendar = viewModel::openCalendar,
                onNotificationSelect = { isEnabled ->
                    viewModel.selectNotification(isEnabled)
                    if (isEnabled && notificationPermission.needsAnswer) {
                        isAskingPermission = true
                        requestPermission()
                    }
                },
                onEdit = viewModel::editMedication,
                onAdd = viewModel::addMedication,
                onRetake = { if (!viewModel.requestRetake()) onRetake() },
                onDeleteBundle = viewModel::requestDeleteBundle,
                onSave = viewModel::save,
            ),
        toastHostState = toastHostState,
        // 권한 창이 떠 있는 동안은 아직 답하기 전이라 뒤에 안내를 두지 않음
        showsPhoneGuide = !isAllowedOnPhone && !isAskingPermission,
        modifier = modifier,
    )

    MedicationConfirmOverlays(uiState = uiState, viewModel = viewModel, onLeave = onBack, onRetake = onRetake)
}

/** 04-05 위에 겹치는 달력 · 04-06 시트 · 확인 팝업 */
@Composable
private fun MedicationConfirmOverlays(
    uiState: MedicationConfirmUiState,
    viewModel: MedicationConfirmViewModel,
    onLeave: () -> Unit,
    onRetake: () -> Unit,
) {
    if (uiState.isCalendarOpen) {
        VisitDateSheet(
            selectedDate = uiState.form.startDate,
            today = uiState.today,
            onSelect = viewModel::selectStartDate,
            onDismiss = viewModel::closeCalendar,
            title = START_DATE_LABEL,
            allowsPast = true,
        )
    }
    uiState.editing?.let { editing ->
        MedicationEditSheet(
            draft = editing.draft,
            startDate = uiState.form.startDate,
            isNew = editing.isNew,
            hasChanges = editing.hasChanges,
            onDraftChange = viewModel::changeDraft,
            onConfirm = viewModel::confirmMedication,
            onDismiss = viewModel::closeSheet,
            onDelete = if (editing.isNew) null else viewModel::requestDeleteMedication,
        )
    }
    if (uiState.isDeleteDialogOpen) {
        DeleteConfirmDialog(
            title = DELETE_DIALOG_TITLE,
            onDismiss = viewModel::dismissDeleteDialog,
            onDelete = viewModel::deleteMedication,
        )
    }
    if (uiState.isDeleteBundleDialogOpen) {
        DeleteConfirmDialog(
            title = DELETE_BUNDLE_DIALOG_TITLE,
            onDismiss = viewModel::dismissDeleteBundleDialog,
            onDelete = viewModel::deleteBundle,
        )
    }
    if (uiState.isRetakeDialogOpen) {
        ItdamDialog(onDismiss = viewModel::dismissRetakeDialog, title = RETAKE_DIALOG_TITLE) {
            ItdamDialogButtons(
                dismissText = CANCEL,
                onDismiss = viewModel::dismissRetakeDialog,
                confirmText = RETAKE_CONFIRM,
                onConfirm = {
                    viewModel.dismissRetakeDialog()
                    onRetake()
                },
            )
        }
    }
    if (uiState.isMissingDialogOpen) {
        MissingMedicationDialog(missing = MissingMedication.BUNDLE, onConfirm = viewModel::confirmMissing)
    }
    if (uiState.isLeaveDialogOpen) {
        ItdamUnsavedChangesDialog(
            onDismiss = viewModel::dismissLeaveDialog,
            onLeave = {
                viewModel.confirmLeave()
                onLeave()
            },
        )
    }
}

/** 04-05에서 사용자가 누르는 일 묶음 */
private class MedicationConfirmActions(
    val onBack: () -> Unit,
    val onRetryLoad: () -> Unit,
    val onBundleNameChange: (String) -> Unit,
    val onOpenCalendar: () -> Unit,
    val onNotificationSelect: (Boolean) -> Unit,
    val onEdit: (Int) -> Unit,
    val onAdd: () -> Unit,
    val onRetake: () -> Unit,
    val onDeleteBundle: () -> Unit,
    val onSave: () -> Unit,
)

@Composable
private fun MedicationConfirmScreen(
    uiState: MedicationConfirmUiState,
    actions: MedicationConfirmActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    showsPhoneGuide: Boolean = false,
) {
    Scaffold(
        // 키보드가 떠도 머리글과 아래 버튼이 보이도록 키보드 위 자리만 씀
        modifier = modifier.imePadding(),
        containerColor = ItdamTheme.colors.bgSurface,
        // High fi 머리글은 뒤로 버튼만 있고 제목 없음, 고치는 상태만 화면정의서의 머리글을 둠
        topBar = { ItdamTopBar(title = if (uiState.isEditing) EDIT_TITLE else "", onBack = actions.onBack) },
        bottomBar = {
            MedicationBottomButton(
                text = SAVE,
                onClick = actions.onSave,
                enabled = uiState.canSave,
                blockedReason = uiState.saveBlock?.reason?.takeIf { uiState.loadState == LoadState.Loaded },
                deleteText = if (uiState.isEditing) DELETE_BUNDLE else null,
                onDelete = actions.onDeleteBundle,
                deleteEnabled = uiState.loadState == LoadState.Loaded && !uiState.isSaving,
            )
        },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState.loadState) {
            LoadState.Loading -> {
                MedicationConfirmSkeleton(modifier = contentModifier)
            }

            LoadState.LoadFailed -> {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                    ItdamLoadError(onRetry = actions.onRetryLoad)
                }
            }

            LoadState.Loaded -> {
                ConfirmForm(uiState = uiState, actions = actions, showsPhoneGuide = showsPhoneGuide, modifier = contentModifier)
            }
        }
    }
}

@Composable
private fun ConfirmForm(
    uiState: MedicationConfirmUiState,
    actions: MedicationConfirmActions,
    showsPhoneGuide: Boolean,
    modifier: Modifier = Modifier,
) {
    val form = uiState.form
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(all = ItdamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
    ) {
        if (uiState.isEditing) {
            ItdamTextField(
                value = form.name,
                onValueChange = actions.onBundleNameChange,
                label = BUNDLE_NAME_LABEL,
                placeholder = BUNDLE_NAME_PLACEHOLDER,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
                Text(
                    text = if (uiState.isFromPhoto) PHOTO_TITLE else TITLE,
                    style = ItdamTheme.typography.semiBold20,
                    color = ItdamTheme.colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                if (uiState.isDraftRestored) DraftRestoredNotice()
            }
        }
        if (uiState.isFromPhoto) RetakeSection(onRetake = actions.onRetake)
        ItdamDateField(
            value = form.startDate.startDateFieldText(),
            placeholder = "",
            onClick = actions.onOpenCalendar,
            label = START_DATE_LABEL,
            modifier = Modifier.fillMaxWidth(),
        )
        if (uiState.asksNotification) {
            NotificationQuestion(selected = form.isNotificationEnabled, onSelect = actions.onNotificationSelect)
            // 저장은 막지 않고 알림이 오지 않는다는 것만 알림
            if (form.isNotificationEnabled == true && showsPhoneGuide) PhoneNotificationGuide()
        }
        MedicationSection(
            medications = form.medications,
            startDate = form.startDate,
            listLabel =
                when {
                    uiState.isEditing -> SAVED_LIST_LABEL
                    uiState.isFromPhoto -> PHOTO_LIST_LABEL
                    else -> NEW_LIST_LABEL
                },
            onEdit = actions.onEdit,
            onAdd = actions.onAdd,
        )
    }
}

/** 사진으로 들어왔을 때의 [다시 촬영하기]와 아래 구분선 */
@Composable
private fun RetakeSection(onRetake: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        ItdamButton(text = RETAKE, onClick = onRetake, type = ItdamButtonType.Inverse)
        Box(modifier = Modifier.fillMaxWidth().height(DividerHeight).background(DividerColor))
    }
}

@Composable
private fun NotificationQuestion(
    selected: Boolean?,
    onSelect: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
        SectionLabel(text = NOTIFICATION_LABEL)
        ItdamChoiceGroup(
            options = listOf(true, false),
            selected = selected,
            onSelect = onSelect,
            label = { if (it) NOTIFICATION_ON else NOTIFICATION_OFF },
        )
    }
}

/** 넣은 약 목록과 바로 아래의 [약 추가하기], 비어 있으면 안내 한 줄 */
@Composable
private fun MedicationSection(
    medications: List<MedicationDraft>,
    startDate: LocalDate,
    listLabel: String,
    onEdit: (Int) -> Unit,
    onAdd: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        if (medications.isEmpty()) {
            Text(text = EMPTY_TEXT, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
        } else {
            SectionLabel(text = "$listLabel ${medications.size}$LIST_LABEL_SUFFIX")
            MedicationListBox(medications = medications, startDate = startDate, onEdit = onEdit)
        }
        MedicationAddButton(text = ADD, onClick = onAdd)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text = text, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textTertiary)
}

private val MedicationBundleSaveBlock.reason: String
    get() =
        when (this) {
            MedicationBundleSaveBlock.NO_NAME -> NO_NAME_REASON
            MedicationBundleSaveBlock.NO_MEDICATION -> NO_MEDICATION_REASON
            MedicationBundleSaveBlock.NEEDS_CHECK -> NEEDS_CHECK_REASON
            MedicationBundleSaveBlock.NOTIFICATION_NOT_ANSWERED -> NOTIFICATION_REASON
        }

// High fi 날짜 칸의 "2026.11.26" 형식
private fun LocalDate.startDateFieldText(): String =
    listOf(year.toString(), month.number.twoDigits(), day.twoDigits()).joinToString(DATE_SEPARATOR)

private fun Int.twoDigits(): String = toString().padStart(DATE_DIGITS, '0')

private const val START_DATE_LABEL = "먹기 시작한 날"
private const val NEW_LIST_LABEL = "입력한 약"
private const val PHOTO_LIST_LABEL = "약봉투에서 읽은 약"
private const val PHOTO_TITLE = "약봉투 정보를 확인해주세요."
private const val RETAKE = "다시 촬영하기"
private const val CANCEL = "취소"
private const val RETAKE_CONFIRM = "다시 촬영"
private const val LIST_LABEL_SUFFIX = "개"
private const val ADD = "약 추가하기"
private const val SAVE = "저장하기"
private const val DELETE_BUNDLE = "약봉투 삭제"
private const val DATE_SEPARATOR = "."
private const val DATE_DIGITS = 2

// 임시 - 화면정의서 04-05 "제목과 빈 목록 문구는 임시", 문구 확정되면 교체
private const val TITLE = "먹는 약을 추가해 주세요"
private const val EMPTY_TEXT = "입력한 약이 없어요"

// 임시 - 화면정의서 04-05 "묶음 고치기"의 임시 문구, 문구 확정되면 교체
private const val EDIT_TITLE = "약 내용 수정"
private const val SAVED_LIST_LABEL = "등록한 약"
private const val DELETE_BUNDLE_DIALOG_TITLE = "이 약 묶음을 삭제할까요?"

// 임시 - 화면정의서 04-06 "팝업 문구는 확인 필요", 문구 확정되면 교체
private const val DELETE_DIALOG_TITLE = "이 약을 삭제할까요?"

// 임시 - 화면정의서에 다시 촬영 확인 문구 없음, 문구 확정되면 교체
private const val RETAKE_DIALOG_TITLE = "다시 촬영하면 지금 목록이 지워져요"

// 임시 - 화면정의서에 이유 문구 없음, 문구 확정되면 교체
private const val NO_NAME_REASON = "약 이름을 적어 주세요"
private const val NO_MEDICATION_REASON = "약을 하나 이상 추가해 주세요"
private const val NEEDS_CHECK_REASON = "확인 필요한 약을 먼저 확인해 주세요"
private const val NOTIFICATION_REASON = "복약 알림을 받을지 골라 주세요"

private val DividerHeight = 1.dp

// High fi 구분선 #E5E5E5와 가까운 원색
private val DividerColor = ItdamPalette.gray200

private const val LARGE_FONT_SCALE = 2f
private val PreviewToday = LocalDate(2026, 12, 22)
private val PreviewActions = MedicationConfirmActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {})

@Composable
private fun MedicationConfirmPreviewContent(uiState: MedicationConfirmUiState) {
    ItdamTheme {
        MedicationConfirmScreen(uiState = uiState, actions = PreviewActions, toastHostState = remember { SnackbarHostState() })
    }
}

private val PreviewForm = MedicationBundleForm(name = "감기약", startDate = PreviewToday)

@Preview
@Composable
private fun MedicationConfirmScreenEmptyPreview() {
    MedicationConfirmPreviewContent(MedicationConfirmUiState(today = PreviewToday, form = PreviewForm))
}

@Preview
@Composable
private fun MedicationConfirmScreenPreview() {
    MedicationConfirmPreviewContent(
        MedicationConfirmUiState(
            today = PreviewToday,
            form = PreviewForm.copy(isNotificationEnabled = true, medications = PreviewMedicationInputs.map { it.toDraft() }),
        ),
    )
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun MedicationConfirmScreenLargeFontPreview() {
    MedicationConfirmPreviewContent(
        MedicationConfirmUiState(today = PreviewToday, form = PreviewForm.copy(medications = PreviewMedicationInputs.map { it.toDraft() })),
    )
}

@Preview
@Composable
private fun MedicationConfirmScreenEditingPreview() {
    MedicationConfirmPreviewContent(
        MedicationConfirmUiState(
            today = PreviewToday,
            form = PreviewForm.copy(isNotificationEnabled = true, medications = PreviewMedicationInputs.map { it.toDraft() }),
            isEditing = true,
        ),
    )
}
