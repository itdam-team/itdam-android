package com.itdam.app.feature.visit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.component.ItdamDateField
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamPickerIcon
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.rule.visitTimeSlots
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * 03-02 진료 일정 입력, 병원 또는 진료과와 방문일을 채워야 [일정 저장]이 켜짐
 * [editingVisitId]가 있으면 저장된 값이 채워진 수정 상태로 열리고 [일정 삭제]를 보여 줌
 * [뒤로]와 시스템 뒤로 가기는 저장하지 않은 입력이 있으면 "저장하지 않고 나갈까요?" 팝업을 띄움
 */
@Composable
internal fun VisitScheduleInputScreen(
    onCreated: (visitId: String, isToday: Boolean) -> Unit,
    onUpdatedOrDeleted: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    editingVisitId: String? = null,
    viewModel: VisitScheduleInputViewModel = koinViewModel { parametersOf(editingVisitId) },
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is VisitScheduleInputEvent.Created -> onCreated(event.visitId, event.isToday)

                VisitScheduleInputEvent.Updated, VisitScheduleInputEvent.Deleted -> onUpdatedOrDeleted()

                // 토스트가 사라지기를 기다리면 다시 눌러 저장에 성공했을 때 이동이 늦어져 따로 띄움
                VisitScheduleInputEvent.SaveFailed -> scope.launch { toastHostState.showSaveFailedToast() }
            }
        }
    }
    BackHandler(onBack = requestBack)

    VisitScheduleInputScreen(
        uiState = uiState,
        actions =
            VisitScheduleInputActions(
                onBack = requestBack,
                onHospitalTextChange = viewModel::changeHospitalText,
                onOpenCalendar = viewModel::openCalendar,
                onToggleTimeChips = viewModel::toggleTimeChips,
                onTimeSelect = viewModel::selectTime,
                onDiseaseToggle = viewModel::toggleDisease,
                onCustomDiseaseNameChange = viewModel::changeCustomDiseaseName,
                onOpenPrepNote = viewModel::openPrepNoteSheet,
                onDelete = viewModel::requestDelete,
                onRetryLoad = viewModel::load,
                onSave = viewModel::save,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    if (uiState.isCalendarOpen) {
        VisitDateSheet(
            selectedDate = uiState.date,
            today = uiState.today,
            onSelect = viewModel::selectDate,
            onDismiss = viewModel::closeCalendar,
        )
    }
    if (uiState.isPrepNoteSheetOpen) {
        PrepNoteSheet(
            prepNote = uiState.prepNote,
            onApply = viewModel::applyPrepNote,
            onDismiss = viewModel::closePrepNoteSheet,
        )
    }
    if (uiState.isDeleteDialogOpen) {
        // 임시 - 문구 확정되면 교체, 화면정의서 03-02 3번의 문구
        ItdamDialog(onDismiss = viewModel::dismissDeleteDialog, title = DELETE_DIALOG_TITLE) {
            ItdamButton(
                text = CANCEL,
                onClick = viewModel::dismissDeleteDialog,
                type = ItdamButtonType.Secondary,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            ItdamButton(text = DELETE, onClick = viewModel::delete, modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        }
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

/** 03-02 화면에서 사용자가 누르는 일 묶음 */
private class VisitScheduleInputActions(
    val onBack: () -> Unit,
    val onHospitalTextChange: (String) -> Unit,
    val onOpenCalendar: () -> Unit,
    val onToggleTimeChips: () -> Unit,
    val onTimeSelect: (LocalTime) -> Unit,
    val onDiseaseToggle: (VisitDisease) -> Unit,
    val onCustomDiseaseNameChange: (String) -> Unit,
    val onOpenPrepNote: () -> Unit,
    val onDelete: () -> Unit,
    val onRetryLoad: () -> Unit,
    val onSave: () -> Unit,
)

@Composable
private fun VisitScheduleInputScreen(
    uiState: VisitScheduleInputUiState,
    actions: VisitScheduleInputActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        // 키보드가 떠도 머리글과 아래 버튼이 보이도록 키보드 위 자리만 씀
        modifier = modifier.imePadding(),
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = actions.onBack) },
        bottomBar = { ItdamBottomButton(text = SAVE, onClick = actions.onSave, enabled = uiState.canSave) },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                ItdamLoadingPlaceholder(modifier = Modifier.padding(innerPadding).fillMaxSize())
            }

            uiState.isLoadFailed -> {
                Box(modifier = Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    ItdamLoadError(onRetry = actions.onRetryLoad)
                }
            }

            else -> {
                VisitScheduleForm(uiState = uiState, actions = actions, modifier = Modifier.padding(innerPadding))
            }
        }
    }
}

@Composable
private fun VisitScheduleForm(
    uiState: VisitScheduleInputUiState,
    actions: VisitScheduleInputActions,
    modifier: Modifier = Modifier,
) {
    // High fi 칸 사이 14를 디자인 시스템 lg로 맞춤
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(all = ItdamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        Text(
            text = HEADER_TITLE,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        ItdamTextField(
            value = uiState.hospitalText,
            onValueChange = actions.onHospitalTextChange,
            label = HOSPITAL_LABEL,
            placeholder = HOSPITAL_PLACEHOLDER,
            modifier = Modifier.fillMaxWidth(),
        )
        ItdamDateField(
            value = uiState.date?.toDisplayText(),
            placeholder = DATE_PLACEHOLDER,
            onClick = actions.onOpenCalendar,
            label = DATE_LABEL,
            modifier = Modifier.fillMaxWidth(),
        )
        ItdamDateField(
            value = uiState.time?.toFieldText(),
            placeholder = TIME_PLACEHOLDER,
            onClick = actions.onToggleTimeChips,
            label = TIME_LABEL,
            icon = ItdamPickerIcon.Dropdown,
            modifier = Modifier.fillMaxWidth(),
        )
        if (uiState.isTimeChipsOpen) {
            TimeChips(selectedTime = uiState.time, onSelect = actions.onTimeSelect)
        }
        DiseaseChoice(
            selected = uiState.disease,
            customDiseaseName = uiState.customDiseaseName,
            showsCustomDiseaseName = uiState.showsCustomDiseaseName,
            onToggle = actions.onDiseaseToggle,
            onCustomDiseaseNameChange = actions.onCustomDiseaseNameChange,
        )
        PrepNoteField(prepNote = uiState.prepNote, onClick = actions.onOpenPrepNote)
        if (uiState.isEditing) {
            ItdamButton(
                text = DELETE_SCHEDULE,
                onClick = actions.onDelete,
                type = ItdamButtonType.Text,
                enabled = !uiState.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 준비할 것 칸, 누르면 시트에서 적고 칸에는 적은 글을 보여 줌 (High fi 03-02 채운 화면의 메모 칸) */
@Composable
private fun PrepNoteField(
    prepNote: String,
    onClick: () -> Unit,
) {
    val colors = ItdamTheme.colors
    // High fi 모서리 15를 디자인 시스템 md로 맞춤
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    val written = prepNote.isNotEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        Text(
            text = PREP_NOTE_LABEL,
            style = ItdamTheme.typography.medium14,
            color = colors.textSecondary,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchSize)
                    .clip(shape)
                    .clickable(role = Role.Button, onClick = onClick)
                    .semantics { contentDescription = PREP_NOTE_LABEL + DESCRIPTION_SEPARATOR + prepNote.ifEmpty { PREP_NOTE_EMPTY } }
                    .background(colors.bgSurface, shape)
                    .border(BorderWidth, colors.borderDefault, shape)
                    // High fi 안쪽 여백 15를 디자인 시스템 lg로 맞춤
                    .padding(all = ItdamTheme.spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            Text(
                text = prepNote.ifEmpty { PREP_NOTE_EMPTY },
                style = ItdamTheme.typography.medium16,
                color = if (written) colors.textPrimary else colors.textDisabled,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT).clearAndSetSemantics {},
            )
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = null,
                tint = colors.borderDefault,
                modifier = Modifier.size(EditIconSize),
            )
        }
    }
}

/** 방문 시간 칩, 오전 · 오후로 나눠 한 줄에 네 개씩 (High fi 03-02) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeChips(
    selectedTime: LocalTime?,
    onSelect: (LocalTime) -> Unit,
) {
    val (morning, afternoon) = visitTimeSlots.partition { it.hour < NOON_HOUR }
    // High fi 오전 · 오후 묶음 사이 35를 디자인 시스템 xl로 맞춤
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl)) {
        listOf(AM_TEXT to morning, PM_TEXT to afternoon).forEach { (period, slots) ->
            Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
                Text(text = period, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
                FlowRow(
                    maxItemsInEachRow = TIME_CHIPS_PER_ROW,
                    horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
                ) {
                    slots.forEach { time ->
                        ItdamChip(
                            text = time.toChipText(),
                            selected = time == selectedTime,
                            role = Role.RadioButton,
                            onClick = { onSelect(time) },
                            modifier = Modifier.widthIn(min = TimeChipMinWidth),
                        )
                    }
                }
            }
        }
    }
}

/** "어떤 병으로 가나요?" 칩과 그 밖의 진료일 때 병명 칸 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiseaseChoice(
    selected: VisitDisease?,
    customDiseaseName: String,
    showsCustomDiseaseName: Boolean,
    onToggle: (VisitDisease) -> Unit,
    onCustomDiseaseNameChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        Text(text = DISEASE_LABEL, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textTertiary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            VisitDisease.entries.forEach { disease ->
                ItdamChip(
                    text = disease.label,
                    selected = selected == disease,
                    role = Role.RadioButton,
                    onClick = { onToggle(disease) },
                )
            }
        }
        if (showsCustomDiseaseName) {
            ItdamTextField(
                value = customDiseaseName,
                onValueChange = onCustomDiseaseNameChange,
                placeholder = CUSTOM_DISEASE_PLACEHOLDER,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private val VisitDisease.label: String
    get() =
        when (this) {
            VisitDisease.HYPERTENSION -> "고혈압"
            VisitDisease.DIABETES -> "당뇨병"
            VisitDisease.OTHER -> "그 밖의 진료"
        }

// High fi 채운 화면의 "2026.12.24" 형식, 월 · 일은 두 자리로 채움
private fun LocalDate.toDisplayText(): String = "$year$DATE_SEPARATOR${month.number.toTwoDigits()}$DATE_SEPARATOR${day.toTwoDigits()}"

// High fi 칩의 "8:00" · "13:30" 형식
private fun LocalTime.toChipText(): String = "$hour$TIME_SEPARATOR${minute.toTwoDigits()}"

// High fi 채운 화면의 "오전 9:00" 형식, 낮 12시부터는 오후
private fun LocalTime.toFieldText(): String {
    val period = if (hour < NOON_HOUR) AM_TEXT else PM_TEXT
    val hour12 = (hour % NOON_HOUR).let { if (it == 0) NOON_HOUR else it }
    return "$period $hour12$TIME_SEPARATOR${minute.toTwoDigits()}"
}

private fun Int.toTwoDigits(): String = toString().padStart(TWO_DIGITS, ZERO_PAD)

private const val TITLE = "일정 입력"
private const val HEADER_TITLE = "진료 일정 입력"
private const val HOSPITAL_LABEL = "병원 또는 진료과"
private const val HOSPITAL_PLACEHOLDER = "병원이나 진료과를 적어 주세요"
private const val DATE_LABEL = "방문일"
private const val DATE_PLACEHOLDER = "YY.MM.DD"
private const val TIME_LABEL = "방문 시간"
private const val TIME_PLACEHOLDER = "00:00"
private const val DISEASE_LABEL = "어떤 병으로 가나요?"
private const val CUSTOM_DISEASE_PLACEHOLDER = "어떤 진료인지 적어 주세요"
private const val PREP_NOTE_LABEL = "준비할 것"
private const val PREP_NOTE_EMPTY = "준비사항 미입력"
private const val DESCRIPTION_SEPARATOR = ", "
private const val SAVE = "일정 저장"
private const val DELETE_SCHEDULE = "일정 삭제"
private const val DELETE_DIALOG_TITLE = "이 진료 일정을 지울까요?"
private const val CANCEL = "취소"
private const val DELETE = "삭제"
private const val AM_TEXT = "오전"
private const val PM_TEXT = "오후"
private const val NOON_HOUR = 12
private const val TIME_CHIPS_PER_ROW = 4
private const val DATE_SEPARATOR = "."
private const val TIME_SEPARATOR = ":"
private const val TWO_DIGITS = 2
private const val ZERO_PAD = '0'

/** 시간 칩 최소 폭, High fi 66, 글자가 커지면 넓어짐 */
private val TimeChipMinWidth = 66.dp

/** 준비할 것 칸의 연필 아이콘 크기, High fi 18 */
private val EditIconSize = 18.dp

private const val LARGE_FONT_SCALE = 2f
private val previewToday = LocalDate(year = 2026, month = 11, day = 20)
private val previewActions = VisitScheduleInputActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})

@Preview
@Composable
private fun VisitScheduleInputScreenPreview() {
    ItdamTheme {
        VisitScheduleInputScreen(
            uiState = VisitScheduleInputUiState(today = previewToday, isTimeChipsOpen = true),
            actions = previewActions,
            toastHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun VisitScheduleInputScreenLargeFontPreview() {
    ItdamTheme {
        VisitScheduleInputScreen(
            uiState =
                VisitScheduleInputUiState(
                    today = previewToday,
                    isEditing = true,
                    hospitalText = "예시내과",
                    date = LocalDate(year = 2026, month = 11, day = 22),
                    time = LocalTime(hour = 14, minute = 0),
                    disease = VisitDisease.OTHER,
                    customDiseaseName = "위염",
                    prepNote = "혈압 수첩 챙기기",
                    isTimeChipsOpen = true,
                ),
            actions = previewActions,
            toastHostState = remember { SnackbarHostState() },
        )
    }
}
