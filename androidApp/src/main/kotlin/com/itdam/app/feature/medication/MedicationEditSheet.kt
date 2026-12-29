package com.itdam.app.feature.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamCheckbox
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.checkPressToggleable
import com.itdam.app.designsystem.component.iconPressIndication
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.DrugCandidate
import com.itdam.app.domain.model.MedicationField
import com.itdam.app.domain.model.MedicationStorage
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.rule.MedicationDraft
import com.itdam.app.domain.rule.MedicationLimits
import com.itdam.app.domain.rule.isValidMedicationDays
import com.itdam.app.domain.rule.limitedInput
import com.itdam.app.feature.home.monthDayText
import kotlinx.datetime.LocalDate
import org.koin.androidx.compose.koinViewModel

/**
 * 04-06 직접 입력 / 수정 시트, 약 하나의 이름 · 투약량 · 시간대 · 용법 · 투약일수 · 주의사항 입력
 * 칸의 순서는 화면정의서 04-06 "칸의 순서"
 * [isNew]면 버튼이 [약 등록하기], 아니면 [약 수정하기], [onDelete]가 있으면 그 왼쪽에 [이 약 삭제]
 * 바로 저장하는 04-02는 저장하는 동안 [isSaving]으로 버튼을 끄고, 실패하면 [toastHostState]로 시트 안에 토스트
 * 약 이름을 적으면 칸 아래에 검색 후보를 보여 주고, 후보를 고르거나 다른 칸을 고치면 접음
 * 적거나 고친 것이 있으면([hasChanges]) 끌어서는 닫히지 않고, [닫기] · 바깥 · 뒤로 가기는 "저장하지 않고 나갈까요?"를 물은 뒤 닫음
 */
@Composable
internal fun MedicationEditSheet(
    draft: MedicationDraft,
    startDate: LocalDate,
    isNew: Boolean,
    hasChanges: Boolean,
    onDraftChange: (MedicationDraft) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    isSaving: Boolean = false,
    toastHostState: SnackbarHostState? = null,
    searchViewModel: DrugSearchViewModel = koinViewModel(),
) {
    val candidates by searchViewModel.candidates.collectAsState()
    // 누르는 순간의 값을 읽도록 상태를 넘기지 않고 함수로 넘김
    val isSettling = remember(searchViewModel) { { searchViewModel.isSettling.value } }
    // 화면에 남아 있는 ViewModel이라, 다음에 연 시트에 앞의 후보가 보이지 않게 함
    DisposableEffect(searchViewModel) { onDispose { searchViewModel.close() } }
    var isCloseDialogOpen by rememberSaveable { mutableStateOf(false) }
    ItdamBottomSheet(
        onDismiss = onDismiss,
        title = TITLE,
        toastHostState = toastHostState,
        dismissible = !hasChanges && !isSaving,
        onBlockedDismiss = { if (!isSaving) isCloseDialogOpen = true },
    ) {
        MedicationEditContent(
            draft = draft,
            startDate = startDate,
            isNew = isNew,
            canConfirm = draft.isComplete && !isSaving,
            candidates = candidates,
            isSettling = isSettling,
            onNameChange = { name ->
                searchViewModel.search(name)
                onDraftChange(draft.withName(name))
            },
            onSelectCandidate = { candidate ->
                searchViewModel.close()
                onDraftChange(draft.withCandidate(candidate))
            },
            onNameFocusLost = searchViewModel::close,
            onDraftChange = {
                searchViewModel.close()
                onDraftChange(it)
            },
            onConfirm = onConfirm,
            onDelete = onDelete,
        )
    }
    if (isCloseDialogOpen) {
        ItdamUnsavedChangesDialog(
            onDismiss = { isCloseDialogOpen = false },
            onLeave = {
                isCloseDialogOpen = false
                onDismiss()
            },
        )
    }
}

// 시트 안쪽 내용, Preview에서도 시트 창 없이 그려 보려고 따로 둠
@Composable
private fun ColumnScope.MedicationEditContent(
    draft: MedicationDraft,
    startDate: LocalDate,
    isNew: Boolean,
    canConfirm: Boolean,
    candidates: List<DrugCandidate>,
    isSettling: () -> Boolean,
    onNameChange: (String) -> Unit,
    onSelectCandidate: (DrugCandidate) -> Unit,
    onNameFocusLost: () -> Unit,
    onDraftChange: (MedicationDraft) -> Unit,
    onConfirm: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    // 칸이 시트보다 길어지면 칸만 스크롤하고 아래 버튼은 항상 보임
    Column(
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        // 이름 칸은 High fi처럼 이름표가 없고, 사진에서 읽지 못했을 때만 확인이 필요하다고 표시
        if (draft.isUnread(MedicationField.NAME)) SectionLabel(text = NAME_LABEL, needsCheck = true)
        // 물리 키보드로 후보 줄에 옮겨 가도 접히지 않도록 이름 칸과 후보를 함께 보고, 옮기는 도중 잠깐 비는 것은 무시
        var hasNameFocus by remember { mutableStateOf(false) }
        LaunchedEffect(hasNameFocus) { if (!hasNameFocus) onNameFocusLost() }
        Column(
            modifier = Modifier.onFocusChanged { hasNameFocus = it.hasFocus },
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            ItdamTextField(
                value = draft.name,
                onValueChange = { onNameChange(limitedInput(draft.name, it, MedicationLimits.NAME_MAX_LENGTH)) },
                placeholder = NAME_LABEL,
                spokenLabel = NAME_LABEL,
                modifier = Modifier.fillMaxWidth(),
            )
            if (candidates.isNotEmpty()) {
                DrugCandidateList(
                    candidates = candidates,
                    onSelect = onSelectCandidate,
                    modifier = Modifier.ignoreTouches(isSettling),
                )
            }
        }
        // 후보 목록이 뜨고 접히면 자리가 밀리는 칸들
        OtherFields(
            draft = draft,
            startDate = startDate,
            onDraftChange = onDraftChange,
            modifier = Modifier.ignoreTouches(isSettling),
        )
    }
    ConfirmButtons(isNew = isNew, canConfirm = canConfirm, onConfirm = onConfirm, onDelete = onDelete)
}

/** 약 이름 아래의 칸들, 투약량 · 시간대 · 용법 · 투약일수 · 주의사항 */
@Composable
private fun OtherFields(
    draft: MedicationDraft,
    startDate: LocalDate,
    onDraftChange: (MedicationDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
            SectionLabel(text = DOSE_LABEL, needsCheck = draft.isUnread(MedicationField.DOSE))
            ItdamTextField(
                value = draft.dose,
                onValueChange = { onDraftChange(draft.copy(dose = limitedInput(draft.dose, it, MedicationLimits.DOSE_MAX_LENGTH))) },
                placeholder = DOSE_PLACEHOLDER,
                spokenLabel = DOSE_LABEL,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        ChipSection(
            label = TIME_SLOT_LABEL,
            needsCheck = draft.isUnread(MedicationField.TIME_SLOTS),
            guide = draft.timingText?.let { "$ENVELOPE_TEXT_PREFIX$it" },
        ) {
            MedicationTimeSlot.entries.forEach { slot ->
                ItdamChip(
                    text = slot.text(),
                    selected = slot in draft.timeSlots,
                    onClick = { onDraftChange(draft.toggleTimeSlot(slot)) },
                )
            }
        }
        ChipSection(label = TIMING_LABEL, needsCheck = draft.isUnread(MedicationField.TIMING)) {
            timingOptions.forEach { timing ->
                ItdamChip(
                    text = timing.text(),
                    selected = draft.timing == timing,
                    role = Role.RadioButton,
                    onClick = { onDraftChange(draft.toggleTiming(timing)) },
                )
            }
        }
        DaysSection(draft = draft, startDate = startDate, onDraftChange = onDraftChange)
        CautionSection(draft = draft, onDraftChange = onDraftChange)
    }
}

/** 이름표와 그 아래 칩 줄, 넘치면 다음 줄로 내림, [guide]는 칩 아래 안내 한 줄 */
@Composable
private fun ChipSection(
    label: String,
    needsCheck: Boolean = false,
    guide: String? = null,
    chips: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
        SectionLabel(text = label, needsCheck = needsCheck)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs),
        ) { chips() }
        guide?.let { Text(text = it, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary) }
    }
}

/** 칸 이름, 약봉투 사진에서 읽지 못한 칸이면 옆에 "확인 필요" */
@Composable
private fun SectionLabel(
    text: String,
    needsCheck: Boolean = false,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textTertiary)
        if (needsCheck) SmallChip(text = NEEDS_CHECK_TEXT, isAsNeeded = false)
    }
}

/** 투약일수 칸과 [계속 먹어요], 아래에 끝나는 날 안내, 필요할 때 먹는 약이면 둘 다 꺼짐 */
@Composable
private fun DaysSection(
    draft: MedicationDraft,
    startDate: LocalDate,
    onDraftChange: (MedicationDraft) -> Unit,
) {
    val continuousInteractionSource = remember { MutableInteractionSource() }
    Column {
        SectionLabel(text = DAYS_LABEL, needsCheck = draft.isUnread(MedicationField.DAYS))
        Spacer(modifier = Modifier.height(ItdamTheme.spacing.sm))
        ItdamTextField(
            value = draft.days.toFieldText(),
            onValueChange = { text -> onDraftChange(draft.copy(days = daysInput(previous = draft.days, text = text))) },
            spokenLabel = DAYS_LABEL,
            placeholder = DAYS_PLACEHOLDER,
            enabled = draft.isDaysEnabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            trailing = {
                Text(
                    text = DAYS_UNIT,
                    style = ItdamTheme.typography.medium16,
                    color = if (draft.isDaysEnabled) ItdamTheme.colors.textSecondary else ItdamTheme.colors.textDisabled,
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier =
                Modifier
                    .heightIn(min = MinTouchSize)
                    .checkPressToggleable(
                        value = draft.isContinuous && draft.isContinuousEnabled,
                        interactionSource = continuousInteractionSource,
                        enabled = draft.isContinuousEnabled,
                        onValueChange = { onDraftChange(draft.copy(isContinuous = it)) },
                    ).padding(end = ItdamTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            ItdamCheckbox(
                checked = draft.isContinuous && draft.isContinuousEnabled,
                onCheckedChange = null,
                modifier = Modifier.iconPressIndication(continuousInteractionSource),
            )
            Text(
                text = CONTINUOUS_TEXT,
                style = ItdamTheme.typography.medium14,
                color = if (draft.isContinuousEnabled) ItdamTheme.colors.textPrimary else ItdamTheme.colors.textDisabled,
            )
        }
        draft.daysGuide(startDate)?.let { guide ->
            Text(text = guide, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
        }
    }
}

/** 「11월 20일부터 11월 26일까지 먹어요.」, 적을 수 없는 일수면 적을 수 있는 범위 */
private fun MedicationDraft.daysGuide(startDate: LocalDate): String? {
    val endDate = endDate(startDate)
    return when {
        endDate != null -> "${startDate.monthDayText()}부터 ${endDate.monthDayText()}까지 먹어요."
        isDaysEnabled && days != null && !isValidMedicationDays(days) -> DAYS_RANGE_GUIDE
        else -> null
    }
}

/** 주의사항 칩과 글자 칸, 글자는 적은 그대로 저장 */
@Composable
private fun CautionSection(
    draft: MedicationDraft,
    onDraftChange: (MedicationDraft) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        ChipSection(label = CAUTION_LABEL) {
            MedicationStorage.entries.forEach { storage ->
                ItdamChip(
                    text = storage.text(),
                    selected = draft.storage == storage,
                    role = Role.RadioButton,
                    onClick = { onDraftChange(draft.toggleStorage(storage)) },
                )
            }
        }
        ItdamTextField(
            value = draft.caution,
            onValueChange = { onDraftChange(draft.copy(caution = limitedInput(draft.caution, it, MedicationLimits.CAUTION_MAX_LENGTH))) },
            placeholder = CAUTION_PLACEHOLDER,
            spokenLabel = CAUTION_LABEL,
            singleLine = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 넓은 [약 등록하기] · [약 수정하기]와 그 왼쪽의 작은 [이 약 삭제] */
@Composable
private fun ConfirmButtons(
    isNew: Boolean,
    canConfirm: Boolean,
    onConfirm: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        onDelete?.let {
            ItdamButton(text = DELETE_TEXT, onClick = it, type = ItdamButtonType.Secondary, modifier = Modifier.fillMaxHeight())
        }
        ItdamButton(
            text = if (isNew) REGISTER_TEXT else EDIT_TEXT,
            onClick = onConfirm,
            enabled = canConfirm,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

// 숫자만 남기고 가장 큰 투약일수의 자릿수까지만 받음
private fun daysInput(
    previous: Int?,
    text: String,
): Int? = limitedInput(previous.toFieldText(), text.filter { it.isDigit() }, DAYS_MAX_DIGITS).toIntOrNull()

private fun Int?.toFieldText(): String = this?.toString().orEmpty()

// High fi 용법 칩 순서
private val timingOptions =
    listOf(MedicationTiming.BEFORE_MEAL, MedicationTiming.AFTER_MEAL, MedicationTiming.WITH_MEAL, MedicationTiming.ANY_TIME)

private const val TITLE = "직접 입력 / 수정"
private const val NAME_LABEL = "약 이름"
private const val DOSE_LABEL = "투약량"
private const val TIME_SLOT_LABEL = "언제 먹나요"
private const val TIMING_LABEL = "용법(복용 방법)"
private const val DAYS_LABEL = "투약일수"
private const val DAYS_UNIT = "일분"
private const val CONTINUOUS_TEXT = "계속 먹어요"
private const val CAUTION_LABEL = "주의사항"
private const val CAUTION_PLACEHOLDER = "약봉투에 적힌 말이나 안내받은 말을 그대로 적어 주세요."
private const val ENVELOPE_TEXT_PREFIX = "약봉투 글자: "
private const val REGISTER_TEXT = "약 등록하기"
private const val EDIT_TEXT = "약 수정하기"
private const val DELETE_TEXT = "이 약 삭제"

// 임시 - 화면정의서와 High fi에 안내 문구 없음, 문구 확정되면 교체
private const val DOSE_PLACEHOLDER = "예) 1정"
private const val DAYS_PLACEHOLDER = "예) 7"
private const val DAYS_RANGE_GUIDE = "${MedicationLimits.MIN_DAYS}일부터 ${MedicationLimits.MAX_DAYS}일까지 적을 수 있어요"

private val DAYS_MAX_DIGITS = MedicationLimits.MAX_DAYS.toString().length
private const val LARGE_FONT_SCALE = 2f

private val PreviewDraft =
    MedicationDraft(
        name = "가상약A정",
        dose = "1정",
        timeSlots = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.DINNER),
        timing = MedicationTiming.AFTER_MEAL,
        days = 7,
        storage = MedicationStorage.ROOM_TEMPERATURE,
    )

@Composable
private fun MedicationEditPreviewContent(
    draft: MedicationDraft,
    onDelete: (() -> Unit)?,
    candidates: List<DrugCandidate> = emptyList(),
) {
    ItdamTheme {
        Box(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) {
            Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
                MedicationEditContent(
                    draft = draft,
                    startDate = LocalDate(2026, 11, 20),
                    isNew = onDelete == null,
                    canConfirm = draft.isComplete,
                    candidates = candidates,
                    isSettling = { false },
                    onNameChange = {},
                    onSelectCandidate = {},
                    onNameFocusLost = {},
                    onDraftChange = {},
                    onConfirm = {},
                    onDelete = onDelete,
                )
            }
        }
    }
}

@Preview
@Composable
private fun MedicationEditSheetNewPreview() {
    MedicationEditPreviewContent(draft = MedicationDraft(), onDelete = null)
}

@Preview
@Composable
private fun MedicationEditSheetCandidatesPreview() {
    MedicationEditPreviewContent(
        draft = MedicationDraft(name = "가상약"),
        onDelete = null,
        candidates = listOf("가상약A정", "가상약B정").map { DrugCandidate(code = it, name = it, imageUrl = null) },
    )
}

@Preview
@Composable
private fun MedicationEditSheetEditPreview() {
    MedicationEditPreviewContent(draft = PreviewDraft, onDelete = {})
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun MedicationEditSheetLargeFontPreview() {
    MedicationEditPreviewContent(draft = PreviewDraft.toggleTimeSlot(MedicationTimeSlot.AS_NEEDED), onDelete = {})
}

@Preview
@Composable
private fun MedicationEditSheetNeedsCheckPreview() {
    MedicationEditPreviewContent(
        draft =
            MedicationDraft(
                name = "가상약Q정",
                dose = "1정",
                timing = MedicationTiming.WITH_MEAL,
                needsCheck = setOf(MedicationField.TIME_SLOTS, MedicationField.DAYS),
                timingText = "식사와 함께",
            ),
        onDelete = {},
    )
}
