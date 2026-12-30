package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamCheckbox
import com.itdam.app.designsystem.component.ItdamChoiceGroup
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamStatusTag
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.checkPressToggleable
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.component.iconPressIndication
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.DiseaseRecord
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordPeriod
import com.itdam.app.domain.model.TreatmentStatus
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-06 병별 기록, 01-05에서 고른 병마다 카드를 두고 펼쳐서 진단 시기 · 병원 · 치료 여부를 적음
 * 비워 둔 칸이 있어도 저장되고, 처음은 01-13 · 수정은 01-04로 이동
 */
@Composable
internal fun DiseaseRecordScreen(
    onSaved: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiseaseRecordViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                DiseaseRecordEvent.Saved -> onSaved()

                // 토스트가 사라지기를 기다리면 다시 눌러 저장에 성공했을 때 이동이 늦어져 따로 띄움
                DiseaseRecordEvent.SaveFailed -> launch { toastHostState.showSaveFailedToast() }
            }
        }
    }
    BackHandler(onBack = requestBack)

    DiseaseRecordScreen(
        uiState = uiState,
        actions =
            DiseaseRecordActions(
                onBack = requestBack,
                onRetry = viewModel::load,
                onToggleExpanded = viewModel::toggleExpanded,
                onOpenPeriodPicker = viewModel::openPeriodPicker,
                onHospitalNameChange = viewModel::changeHospitalName,
                onToggleHospitalUnknown = viewModel::toggleHospitalUnknown,
                onToggleTreatment = viewModel::toggleTreatment,
                onSave = viewModel::save,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    uiState.periodPickingDisease?.let { diseaseName ->
        YearPickerSheet(
            title = PERIOD_LABEL,
            years = uiState.years,
            selected = uiState.records.firstOrNull { it.diseaseName == diseaseName }?.period,
            onSelect = viewModel::selectPeriod,
            onDismiss = viewModel::closePeriodPicker,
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

/** 01-06 화면에서 사용자가 누르는 일 묶음, 병 이름으로 카드를 가름 */
private class DiseaseRecordActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onToggleExpanded: (String) -> Unit,
    val onOpenPeriodPicker: (String) -> Unit,
    val onHospitalNameChange: (String, String) -> Unit,
    val onToggleHospitalUnknown: (String) -> Unit,
    val onToggleTreatment: (String, TreatmentStatus) -> Unit,
    val onSave: () -> Unit,
)

@Composable
private fun DiseaseRecordScreen(
    uiState: DiseaseRecordUiState,
    actions: DiseaseRecordActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        // 키보드가 떠도 머리글과 아래 버튼이 보이도록 키보드 위 자리만 씀
        modifier = modifier.imePadding(),
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = QuestionnaireItem.DIAGNOSED_DISEASE.stepTitle, onBack = actions.onBack) },
        bottomBar = { ItdamBottomButton(text = SAVE, onClick = actions.onSave, enabled = uiState.canSave) },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState.loadState) {
            LoadState.Loading -> {
                DiseaseRecordSkeleton(modifier = contentModifier)
            }

            LoadState.LoadFailed -> {
                ItdamLoadError(onRetry = actions.onRetry, modifier = contentModifier)
            }

            LoadState.Loaded -> {
                Column(
                    modifier =
                        contentModifier
                            .verticalScroll(rememberScrollState())
                            // High fi 머리글 아래 19를 xl로 맞춤
                            .padding(
                                start = ItdamTheme.spacing.xl,
                                top = ItdamTheme.spacing.xl,
                                end = ItdamTheme.spacing.xl,
                                bottom = ItdamTheme.spacing.lg,
                            ),
                    // High fi 질문과 카드, 카드 사이 19 · 21을 xl로 맞춤
                    verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
                ) {
                    QuestionHeader(question = QUESTION)
                    uiState.records.forEach { record ->
                        DiseaseCard(
                            record = record,
                            expanded = record.diseaseName in uiState.expandedDiseases,
                            actions = actions,
                        )
                    }
                }
            }
        }
    }
}

/** 병 하나의 카드, 머리를 누르면 펼치고 접음 (High fi 병 카드 기준) */
@Composable
private fun DiseaseCard(
    record: DiseaseRecord,
    expanded: Boolean,
    actions: DiseaseRecordActions,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(ItdamTheme.colors.bgSurface, shape)
                .border(BorderWidth, ItdamTheme.colors.borderDefault, shape)
                .padding(ItdamTheme.spacing.lg),
        // High fi 카드 안 간격 15를 lg로 맞춤
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        DiseaseCardHeader(record = record, expanded = expanded, onClick = { actions.onToggleExpanded(record.diseaseName) })
        if (expanded) {
            HorizontalDivider(thickness = BorderWidth, color = DividerColor)
            DiseaseFields(record = record, actions = actions)
        }
    }
}

/** 카드 머리, 병 이름 아래 상태 태그와 접혔을 때의 요약 태그, 오른쪽 ∨ (펼치면 ∧) */
@Composable
private fun DiseaseCardHeader(
    record: DiseaseRecord,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchSize)
                .contentPressClickable(onClickLabel = if (expanded) COLLAPSE else EXPAND, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        Column(
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            // High fi 이름과 태그 사이 10을 md로 맞춤
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        ) {
            Text(text = record.diseaseName, style = ItdamTheme.typography.medium16, color = ItdamTheme.colors.textPrimary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
            ) {
                ItdamStatusTag(
                    text = if (record.isComplete) STATUS_COMPLETE else STATUS_WRITING,
                    completed = record.isComplete,
                )
                record.summary.takeIf { !expanded && it.isNotEmpty() }?.let { ItdamStatusTag(text = it) }
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_expand_large),
            contentDescription = null,
            tint = ItdamTheme.colors.iconDefault,
            modifier =
                Modifier
                    .size(ExpandIconSize)
                    .rotate(if (expanded) EXPANDED_ROTATION else COLLAPSED_ROTATION),
        )
    }
}

@Composable
private fun DiseaseFields(
    record: DiseaseRecord,
    actions: DiseaseRecordActions,
) {
    val name = record.diseaseName
    val hospitalUnknownInteractionSource = remember { MutableInteractionSource() }
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
        PeriodField(
            period = record.period,
            placeholder = PERIOD_PLACEHOLDER,
            onClick = { actions.onOpenPeriodPicker(name) },
            label = PERIOD_LABEL,
            modifier = Modifier.fillMaxWidth(),
        )
        ItdamTextField(
            value = record.hospitalName.orEmpty(),
            onValueChange = { actions.onHospitalNameChange(name, it) },
            label = HOSPITAL_LABEL,
            placeholder = HOSPITAL_PLACEHOLDER,
            enabled = !record.isHospitalUnknown,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier =
                Modifier
                    .heightIn(min = MinTouchSize)
                    .checkPressToggleable(
                        value = record.isHospitalUnknown,
                        interactionSource = hospitalUnknownInteractionSource,
                        onValueChange = { actions.onToggleHospitalUnknown(name) },
                    ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            ItdamCheckbox(
                checked = record.isHospitalUnknown,
                onCheckedChange = null,
                modifier = Modifier.iconPressIndication(hospitalUnknownInteractionSource),
            )
            Text(text = HOSPITAL_UNKNOWN, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
        }
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
            Text(text = TREATMENT_LABEL, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
            ItdamChoiceGroup(
                options = TreatmentStatus.entries,
                selected = record.treatment,
                onSelect = { actions.onToggleTreatment(name, it) },
                label = { it.label },
            )
        }
    }
}

/** 접힌 카드의 요약 태그 글, 예: "2022년 / 예시의원 / 치료 중", 비워 둔 칸은 빼고 모두 비면 빈 글 */
private val DiseaseRecord.summary: String
    get() {
        val hospital = if (isHospitalUnknown) HOSPITAL_UNKNOWN_SUMMARY else hospitalName?.trim()?.ifEmpty { null }
        return listOfNotNull(period?.displayText, hospital, treatment?.label).joinToString(SUMMARY_SEPARATOR)
    }

/**
 * "지금도 치료받고 있나요?"의 선택 버튼 글
 * 임시 - 화면정의서 "메디컬 확인 필요", 뜻과 문구 확정되면 교체
 */
private val TreatmentStatus.label: String
    get() =
        when (this) {
            TreatmentStatus.IN_TREATMENT -> "치료 중"
            TreatmentStatus.NOT_TREATED -> "치료 안 함"
            TreatmentStatus.NOT_SURE -> "잘 모르겠어요"
        }

private const val QUESTION = "진단받은 병에 대해 자세히 알려 주세요"

// TalkBack이 카드 머리를 누르면 일어날 일로 읽는 이름, 접기 머리글과 같음
private const val EXPAND = "펼치기"
private const val COLLAPSE = "접기"
private const val PERIOD_LABEL = "진단 시기"
private const val PERIOD_PLACEHOLDER = "연도 고르기"
private const val HOSPITAL_LABEL = "진단받은 병원"
private const val HOSPITAL_PLACEHOLDER = "이름"
private const val HOSPITAL_UNKNOWN = "병원 이름을 몰라요"
private const val TREATMENT_LABEL = "지금도 치료받고 있나요?"
private const val SAVE = "작성 내용 저장"
private const val STATUS_COMPLETE = "입력 완료"
private const val STATUS_WRITING = "작성 중"
private const val SUMMARY_SEPARATOR = " / "

// 임시 - 요약 태그의 [병원 이름을 몰라요] 표기 확정되면 교체
private const val HOSPITAL_UNKNOWN_SUMMARY = "병원 모름"

/** ∨ 아이콘 크기, High fi 30 */
private val ExpandIconSize = 30.dp

/** 펼쳤을 때 ∨를 ∧로 돌리는 각도, 접기 머리글과 같음 */
private const val EXPANDED_ROTATION = 180f
private const val COLLAPSED_ROTATION = 0f

// High fi 구분선 #EEEEEE, 맞는 색 역할이 없어 원색을 씀
private val DividerColor = ItdamPalette.gray200

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_COMPLETE_DISEASE = "고혈압"
private const val PREVIEW_EDITING_DISEASE = "당뇨병"
private const val PREVIEW_YEAR = 2022
private const val PREVIEW_HOSPITAL = "예시의원"

private val PreviewUiState =
    DiseaseRecordUiState(
        loadState = LoadState.Loaded,
        records =
            listOf(
                DiseaseRecord(
                    diseaseName = PREVIEW_COMPLETE_DISEASE,
                    period = RecordPeriod.Year(PREVIEW_YEAR),
                    hospitalName = PREVIEW_HOSPITAL,
                    treatment = TreatmentStatus.IN_TREATMENT,
                ),
                DiseaseRecord(diseaseName = PREVIEW_EDITING_DISEASE, isHospitalUnknown = true),
            ),
        expandedDiseases = setOf(PREVIEW_EDITING_DISEASE),
    )

private val PreviewActions =
    DiseaseRecordActions(
        onBack = {},
        onRetry = {},
        onToggleExpanded = {},
        onOpenPeriodPicker = {},
        onHospitalNameChange = { _, _ -> },
        onToggleHospitalUnknown = {},
        onToggleTreatment = { _, _ -> },
        onSave = {},
    )

@Preview
@Composable
private fun DiseaseRecordScreenPreview() {
    ItdamTheme {
        DiseaseRecordScreen(uiState = PreviewUiState, actions = PreviewActions, toastHostState = SnackbarHostState())
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun DiseaseRecordScreenLargeFontPreview() {
    ItdamTheme {
        DiseaseRecordScreen(uiState = PreviewUiState, actions = PreviewActions, toastHostState = SnackbarHostState())
    }
}
