package com.itdam.app.feature.visit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamChoiceGroup
import com.itdam.app.designsystem.component.ItdamDateField
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogButtons
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamPickerIcon
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.pressColorClickable
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.MedicationChange
import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitDisease
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * 03-09 진료 요약, 수치 · 들은 설명 · 약 변경 여부 · 다음 예약을 적고 [저장하기]로 저장한 뒤 03-10
 * 오늘 진료의 요약을 처음 저장할 때는 "진료를 종료하시겠어요?"를 물음 (High fi 종료 팝업)
 * [showsDelete]면 03-01의 지난 진료 카드로 들어온 것이라 [이 진료 기록 삭제]를 보여 줌
 */
@Composable
internal fun VisitSummaryScreen(
    visitId: String,
    showsDelete: Boolean,
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
    onMissing: () -> Unit,
    onRegisterMedication: () -> Unit,
    onClose: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VisitSummaryViewModel = koinViewModel { parametersOf(visitId) },
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val leave: (VisitSummaryLeaveTarget) -> Unit = { target ->
        when (target) {
            VisitSummaryLeaveTarget.BACK -> onBack()
            VisitSummaryLeaveTarget.CLOSE -> onClose()
        }
    }
    val requestLeave: (VisitSummaryLeaveTarget) -> Unit = { target -> if (!viewModel.requestLeave(target)) leave(target) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                VisitSummaryEvent.Saved -> onSaved()

                VisitSummaryEvent.Deleted -> onDeleted()

                VisitSummaryEvent.NextVisitDatePassed -> scope.launch { toastHostState.showPastDateToast() }

                // 토스트가 사라지기를 기다리면 다시 눌러 저장에 성공했을 때 이동이 늦어져 따로 띄움
                VisitSummaryEvent.SaveFailed -> scope.launch { toastHostState.showSaveFailedToast() }
            }
        }
    }
    BackHandler { requestLeave(VisitSummaryLeaveTarget.BACK) }

    VisitSummaryScreen(
        uiState = uiState,
        showsDelete = showsDelete,
        actions =
            VisitSummaryActions(
                onBack = { requestLeave(VisitSummaryLeaveTarget.BACK) },
                onClose = { requestLeave(VisitSummaryLeaveTarget.CLOSE) },
                onRetry = viewModel::load,
                onChangeVitals = viewModel::changeVitals,
                onChangeHeardExplanation = viewModel::changeHeardExplanation,
                onToggleMedicationChange = viewModel::toggleMedicationChange,
                onRegisterMedication = onRegisterMedication,
                onToggleNextVisit = viewModel::toggleNextVisit,
                onOpenCalendar = viewModel::openCalendar,
                onToggleTimeChips = viewModel::toggleTimeChips,
                onSelectTime = viewModel::selectNextVisitTime,
                onChangePrepNote = viewModel::changeNextVisitPrepNote,
                onDelete = viewModel::requestDelete,
                onSave = viewModel::requestSave,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    if (uiState.isCalendarOpen) {
        VisitDateSheet(
            selectedDate = uiState.nextVisitDate,
            today = uiState.today,
            onSelect = viewModel::selectNextVisitDate,
            onDismiss = viewModel::closeCalendar,
            title = NEXT_VISIT_LABEL,
        )
    }
    if (uiState.isEndDialogOpen) {
        ItdamDialog(onDismiss = viewModel::dismissEndDialog, title = END_DIALOG_TITLE, message = END_DIALOG_MESSAGE) {
            ItdamDialogButtons(
                dismissText = END_DIALOG_NO,
                onDismiss = viewModel::dismissEndDialog,
                confirmText = END_DIALOG_YES,
                onConfirm = viewModel::confirmEnd,
            )
        }
    }
    if (uiState.isDeleteDialogOpen) {
        // 임시 - 문구 확정되면 교체, 화면정의서 03-09 6번의 문구
        ItdamDialog(onDismiss = viewModel::dismissDeleteDialog, title = DELETE_DIALOG_TITLE) {
            ItdamDialogButtons(
                dismissText = CANCEL,
                onDismiss = viewModel::dismissDeleteDialog,
                confirmText = DELETE,
                onConfirm = viewModel::delete,
            )
        }
    }
    if (uiState.isMissingDialogOpen) {
        MissingVisitDialog(
            onConfirm = {
                viewModel.dismissMissingDialog()
                onMissing()
            },
        )
    }
    // 임시 - 기기 임시저장 나오면 교체, 화면정의서 03-09는 팝업 없이 나가고 적던 내용을 기기에 남김
    uiState.leaveTarget?.let { target ->
        ItdamUnsavedChangesDialog(
            onDismiss = viewModel::dismissLeaveDialog,
            onLeave = {
                viewModel.dismissLeaveDialog()
                leave(target)
            },
        )
    }
}

/** 03-09 화면에서 사용자가 누르고 적는 일 묶음 */
private class VisitSummaryActions(
    val onBack: () -> Unit,
    val onClose: () -> Unit,
    val onRetry: () -> Unit,
    val onChangeVitals: ((VitalsInput) -> VitalsInput) -> Unit,
    val onChangeHeardExplanation: (String) -> Unit,
    val onToggleMedicationChange: (MedicationChange) -> Unit,
    val onRegisterMedication: () -> Unit,
    val onToggleNextVisit: (NextVisitAnswer) -> Unit,
    val onOpenCalendar: () -> Unit,
    val onToggleTimeChips: () -> Unit,
    val onSelectTime: (LocalTime) -> Unit,
    val onChangePrepNote: (String) -> Unit,
    val onDelete: () -> Unit,
    val onSave: () -> Unit,
)

@Composable
private fun VisitSummaryScreen(
    uiState: VisitSummaryUiState,
    showsDelete: Boolean,
    actions: VisitSummaryActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val isLoaded = !uiState.isLoading && !uiState.isLoadFailed
    Scaffold(
        // 키보드가 떠도 머리글과 아래 버튼이 보이도록 키보드 위 자리만 씀
        modifier = modifier.imePadding(),
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = actions.onBack, onClose = actions.onClose) },
        bottomBar = {
            if (isLoaded) VitalsSaveBar(problem = uiState.vitalsProblem, enabled = uiState.canSave, onSave = actions.onSave)
        },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when {
            uiState.isLoading -> {
                VisitSummarySkeleton(modifier = contentModifier)
            }

            uiState.isLoadFailed -> {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                    ItdamLoadError(onRetry = actions.onRetry)
                }
            }

            else -> {
                VisitSummaryForm(uiState = uiState, showsDelete = showsDelete, actions = actions, modifier = contentModifier)
            }
        }
    }
}

@Composable
private fun VisitSummaryForm(
    uiState: VisitSummaryUiState,
    showsDelete: Boolean,
    actions: VisitSummaryActions,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(all = spacing.xl),
        // High fi 구역 사이 24
        verticalArrangement = Arrangement.spacedBy(spacing.xl + spacing.xs),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Text(
                text = HEADLINE,
                style = ItdamTheme.typography.semiBold20,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = GUIDE, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textTertiary)
        }
        if (uiState.showsBloodPressure) BloodPressureFields(vitals = uiState.vitals, onChange = actions.onChangeVitals)
        if (uiState.showsBloodSugar) BloodSugarFields(vitals = uiState.vitals, onChange = actions.onChangeVitals)
        // High fi 이름표와 칸 사이 9를 디자인 시스템 sm으로 맞춤
        SummarySection(label = HEARD_LABEL, labelGap = spacing.sm) {
            ItdamTextField(
                value = uiState.heardExplanation,
                onValueChange = actions.onChangeHeardExplanation,
                placeholder = HEARD_PLACEHOLDER,
                singleLine = false,
                minLines = HEARD_MIN_LINES,
            )
        }
        SummarySection(label = MEDICATION_LABEL, labelGap = spacing.md) {
            ItdamChoiceGroup(
                options = MedicationChange.entries,
                selected = uiState.medicationChange,
                onSelect = actions.onToggleMedicationChange,
                label = { it.label },
            )
            if (uiState.showsMedicationRegister) RegisterMedicationButton(onClick = actions.onRegisterMedication)
        }
        // High fi 이름표와 칩 사이 6을 디자인 시스템 sm으로 맞춤
        SummarySection(label = NEXT_VISIT_LABEL, labelGap = spacing.sm) {
            ItdamChoiceGroup(
                options = NextVisitAnswer.entries,
                selected = uiState.nextVisit,
                onSelect = actions.onToggleNextVisit,
                label = { it.label },
                enabled = uiState.canEditNextVisit,
            )
            if (uiState.showsNextVisitFields) NextVisitFields(uiState = uiState, actions = actions)
            if (!uiState.canEditNextVisit) {
                Text(text = NEXT_VISIT_LOCKED_TEXT, style = ItdamTheme.typography.medium12, color = ItdamTheme.colors.textTertiary)
            }
        }
        if (showsDelete) {
            ItdamButton(
                text = DELETE_RECORD,
                onClick = actions.onDelete,
                type = ItdamButtonType.Text,
                enabled = !uiState.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 이름표와 그 아래 칸 · 칩, 칸 사이는 High fi 12 */
@Composable
private fun SummarySection(
    label: String,
    labelGap: Dp,
    content: @Composable () -> Unit,
) {
    Column {
        Text(text = label, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
        Spacer(modifier = Modifier.height(labelGap))
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) { content() }
    }
}

/** [바뀌었어요]를 골랐을 때의 [받은 약봉투 등록하기], 파란 테두리와 알약 아이콘 (High fi 03-09) */
@Composable
private fun RegisterMedicationButton(onClick: () -> Unit) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchSize)
                .pressColorClickable(shape = shape, color = colors.bgSurface, pressedColor = colors.bgBrandSubtle, onClick = onClick)
                .border(BorderWidth, colors.borderBrand, shape)
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm, Alignment.CenterHorizontally),
    ) {
        Text(
            text = REGISTER_MEDICATION,
            style = ItdamTheme.typography.semiBold14,
            color = colors.textBrand,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(weight = FILL_REMAINING_WEIGHT, fill = false),
        )
        Icon(
            painter = painterResource(R.drawable.ic_pill_outline),
            contentDescription = null,
            tint = colors.textBrand,
            modifier = Modifier.size(PillIconSize),
        )
    }
}

/** [있어요]를 골랐을 때의 날짜 · 시각 칸과 검사 · 준비사항 칸, 시각 칸을 누르면 아래에 시간 칩 */
@Composable
private fun NextVisitFields(
    uiState: VisitSummaryUiState,
    actions: VisitSummaryActions,
) {
    NextVisitDateTimeFields(uiState = uiState, actions = actions)
    if (uiState.isTimeChipsOpen) {
        VisitTimeChips(selectedTime = uiState.nextVisitTime, onSelect = actions.onSelectTime)
    }
    ItdamTextField(
        value = uiState.nextVisitPrepNote,
        onValueChange = actions.onChangePrepNote,
        placeholder = PREP_NOTE_PLACEHOLDER,
        enabled = uiState.canEditNextVisit,
        singleLine = false,
        // High fi에 이름표가 없어 화면 읽기에서만 칸 이름을 알려 줌
        spokenLabel = PREP_NOTE_LABEL,
    )
}

/** 날짜 칸과 시각 칸, 반씩 나란히 두고 글자가 커지면 위아래로 놓음 */
@Composable
private fun NextVisitDateTimeFields(
    uiState: VisitSummaryUiState,
    actions: VisitSummaryActions,
) {
    val spacing = ItdamTheme.spacing
    PairedFields(
        widestTexts = listOf(WidestDate.visitDateFieldText(), WidestTime.visitTimeFieldText()),
        extraWidth = spacing.lg * 2 + spacing.sm + PickerIconSize,
        first = { fieldModifier ->
            ItdamDateField(
                value = uiState.nextVisitDate?.visitDateFieldText(),
                placeholder = VISIT_DATE_PLACEHOLDER,
                onClick = actions.onOpenCalendar,
                spokenLabel = NEXT_VISIT_DATE_LABEL,
                enabled = uiState.canEditNextVisit,
                modifier = fieldModifier,
            )
        },
        second = { fieldModifier ->
            ItdamDateField(
                value = uiState.nextVisitTime?.visitTimeFieldText(),
                placeholder = VISIT_TIME_PLACEHOLDER,
                onClick = actions.onToggleTimeChips,
                spokenLabel = NEXT_VISIT_TIME_LABEL,
                enabled = uiState.canEditNextVisit,
                icon = ItdamPickerIcon.Dropdown,
                modifier = fieldModifier,
            )
        },
    )
}

private val MedicationChange.label: String
    get() =
        when (this) {
            MedicationChange.SAME -> "그대로예요"
            MedicationChange.CHANGED -> "바뀌었어요"
        }

private val NextVisitAnswer.label: String
    get() =
        when (this) {
            NextVisitAnswer.NONE -> "없어요"
            NextVisitAnswer.SCHEDULED -> "있어요"
            NextVisitAnswer.UNDECIDED -> "아직 몰라요"
        }

private const val TITLE = "진료 요약 레포트"
private const val HEADLINE = "방금 한 진료를 기록해주세요"
private const val GUIDE = "이 내용은 건강 레포트에 기록되어 다음 진료에 도움이 됩니다"
private const val HEARD_LABEL = "들은 설명"
private const val HEARD_PLACEHOLDER = "의료진에게 들은 내용을 적어주세요"
private const val MEDICATION_LABEL = "약이 바뀌었나요?"
private const val REGISTER_MEDICATION = "받은 약봉투 등록하기"
private const val NEXT_VISIT_LABEL = "다음 예약 일정"
private const val NEXT_VISIT_DATE_LABEL = "다음 예약 날짜"
private const val NEXT_VISIT_TIME_LABEL = "다음 예약 시각"
private const val PREP_NOTE_LABEL = "검사 · 준비사항"
private const val PREP_NOTE_PLACEHOLDER = "다음 진료 전 준비할 일이 있다면 적어주세요."

// 임시 - 문구 확정되면 교체
private const val NEXT_VISIT_LOCKED_TEXT = "이미 오늘이거나 지난 예약이라 여기서 고칠 수 없어요"
private const val END_DIALOG_TITLE = "진료를 종료하시겠어요?"
private const val END_DIALOG_MESSAGE = "지금까지 입력한 내용이 저장됩니다"
private const val END_DIALOG_NO = "아니요"
private const val END_DIALOG_YES = "네"
private const val DELETE_RECORD = "이 진료 기록 삭제"
private const val DELETE_DIALOG_TITLE = "이 진료 기록을 지울까요?"
private const val CANCEL = "취소"
private const val DELETE = "삭제"

/** 들은 설명 칸의 처음 줄 수, High fi 글 자리 높이 66 */
internal const val HEARD_MIN_LINES = 3

/** 약봉투 등록 버튼의 알약 아이콘 크기, High fi 20 */
private val PillIconSize = 20.dp

/** 날짜 · 시각 칸의 오른쪽 아이콘 크기, High fi 24 */
private val PickerIconSize = 24.dp

/** 칸에 들어가는 가장 긴 글자, 날짜는 늘 열 자리이고 시각은 두 자리 시 */
private val WidestDate = LocalDate(year = 2026, month = 10, day = 20)
private val WidestTime = LocalTime(hour = 10, minute = 0)

private const val LARGE_FONT_SCALE = 2f
private val PreviewNextVisitDate = LocalDate(year = 2027, month = 2, day = 22)
private val previewUiState =
    VisitSummaryUiState(today = LocalDate(year = 2026, month = 11, day = 22), disease = VisitDisease.HYPERTENSION, isLoading = false)
private val previewFilledUiState =
    previewUiState.copy(
        disease = VisitDisease.DIABETES,
        vitals = VitalsInput(bloodSugarText = "110"),
        heardExplanation = "약은 용량 그대로, 3개월 뒤 피검사",
        medicationChange = MedicationChange.CHANGED,
        nextVisit = NextVisitAnswer.SCHEDULED,
        nextVisitDate = PreviewNextVisitDate,
        nextVisitTime = LocalTime(hour = 10, minute = 30),
        nextVisitPrepNote = "공복으로 오기",
    )
private val previewLockedUiState = previewFilledUiState.copy(today = PreviewNextVisitDate, saved = previewFilledUiState.editedSummary)

@Composable
private fun VisitSummaryPreview(
    uiState: VisitSummaryUiState,
    showsDelete: Boolean = false,
) {
    ItdamTheme {
        VisitSummaryScreen(
            uiState = uiState,
            showsDelete = showsDelete,
            actions = VisitSummaryActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}),
            toastHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview
@Composable
private fun VisitSummaryScreenPreview() {
    VisitSummaryPreview(previewUiState)
}

@Preview(heightDp = 1100)
@Composable
private fun VisitSummaryScreenFilledPreview() {
    VisitSummaryPreview(previewFilledUiState, showsDelete = true)
}

@Preview(heightDp = 1100)
@Composable
private fun VisitSummaryScreenNextVisitLockedPreview() {
    VisitSummaryPreview(previewLockedUiState, showsDelete = true)
}

@Preview(fontScale = LARGE_FONT_SCALE, heightDp = 2000)
@Composable
private fun VisitSummaryScreenLargeFontPreview() {
    VisitSummaryPreview(previewFilledUiState, showsDelete = true)
}
