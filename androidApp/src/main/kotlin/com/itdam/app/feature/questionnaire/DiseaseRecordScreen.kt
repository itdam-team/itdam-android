package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamCard
import com.itdam.app.designsystem.component.ItdamCheckbox
import com.itdam.app.designsystem.component.ItdamChoiceGroup
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.DiseaseRecord
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordPeriod
import com.itdam.app.domain.model.TreatmentStatus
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
                DiseaseRecordEvent.SaveFailed -> toastHostState.showSaveFailedToast()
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
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = QuestionnaireItem.DIAGNOSED_DISEASE.stepTitle, onBack = actions.onBack) },
        bottomBar = { ItdamBottomButton(text = SAVE, onClick = actions.onSave, enabled = uiState.canSave) },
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
                Column(
                    modifier =
                        contentModifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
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

@Composable
private fun DiseaseCard(
    record: DiseaseRecord,
    expanded: Boolean,
    actions: DiseaseRecordActions,
) {
    val name = record.diseaseName
    ItdamCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchSize)
                    .clickable(role = Role.Button, onClick = { actions.onToggleExpanded(name) }),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            Column(modifier = Modifier.weight(FILL_REMAINING_WEIGHT)) {
                Text(text = name, style = ItdamTheme.typography.semiBold16, color = ItdamTheme.colors.textPrimary)
                if (!expanded) {
                    Text(text = record.summary, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
                }
            }
            Text(
                text = if (expanded) COLLAPSE else EXPAND,
                style = ItdamTheme.typography.regular14,
                color = ItdamTheme.colors.textPrimary,
            )
        }
        if (expanded) {
            DiseaseFields(record = record, actions = actions)
        }
    }
}

@Composable
private fun DiseaseFields(
    record: DiseaseRecord,
    actions: DiseaseRecordActions,
) {
    val name = record.diseaseName
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        FieldGroup(label = PERIOD_LABEL) {
            PeriodField(
                period = record.period,
                placeholder = PERIOD_PLACEHOLDER,
                onClick = { actions.onOpenPeriodPicker(name) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        FieldGroup(label = HOSPITAL_LABEL) {
            ItdamTextField(
                value = record.hospitalName.orEmpty(),
                onValueChange = { actions.onHospitalNameChange(name, it) },
                placeholder = HOSPITAL_PLACEHOLDER,
                enabled = !record.isHospitalUnknown,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier =
                    Modifier
                        .heightIn(min = MinTouchSize)
                        .toggleable(
                            value = record.isHospitalUnknown,
                            role = Role.Checkbox,
                            onValueChange = { actions.onToggleHospitalUnknown(name) },
                        ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
            ) {
                ItdamCheckbox(checked = record.isHospitalUnknown, onCheckedChange = null)
                Text(text = HOSPITAL_UNKNOWN, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textPrimary)
            }
        }
        FieldGroup(label = TREATMENT_LABEL) {
            ItdamChoiceGroup(
                options = TreatmentStatus.entries,
                selected = record.treatment,
                onSelect = { actions.onToggleTreatment(name, it) },
                label = { it.label },
            )
        }
    }
}

/** 이름표가 위에 붙은 입력 묶음 */
@Composable
private fun FieldGroup(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        Text(text = label, style = ItdamTheme.typography.semiBold14, color = ItdamTheme.colors.textPrimary)
        content()
    }
}

/** 접힌 카드의 한 줄 요약, 예: "입력 완료 · 2022년 / 예시의원 / 치료 중", 비워 둔 칸은 뺌 */
private val DiseaseRecord.summary: String
    get() {
        val hospital = if (isHospitalUnknown) HOSPITAL_UNKNOWN_SUMMARY else hospitalName?.trim()?.ifEmpty { null }
        val parts = listOfNotNull(period?.displayText, hospital, treatment?.label)
        val status = if (isComplete) STATUS_COMPLETE else STATUS_WRITING
        return if (parts.isEmpty()) status else "$status · ${parts.joinToString(SUMMARY_SEPARATOR)}"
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
private const val EXPAND = "펼치기 ∨"
private const val COLLAPSE = "접기 ∧"
private const val PERIOD_LABEL = "진단 시기"
private const val PERIOD_PLACEHOLDER = "연도 고르기"
private const val HOSPITAL_LABEL = "진단받은 병원"
private const val HOSPITAL_PLACEHOLDER = "병원 이름 입력"
private const val HOSPITAL_UNKNOWN = "병원을 몰라요"
private const val TREATMENT_LABEL = "지금도 치료받고 있나요?"
private const val SAVE = "작성 내용 저장"
private const val STATUS_COMPLETE = "입력 완료"
private const val STATUS_WRITING = "작성 중"
private const val SUMMARY_SEPARATOR = " / "

// 임시 - 요약 줄의 [병원을 몰라요] 표기 확정되면 교체 (2026-12-14 사용자 결정)
private const val HOSPITAL_UNKNOWN_SUMMARY = "병원 모름"

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_YEAR = 2022
private const val PREVIEW_HOSPITAL = "예시의원"

private val PreviewUiState =
    DiseaseRecordUiState(
        loadState = LoadState.Loaded,
        records =
            listOf(
                DiseaseRecord(
                    diseaseName = PresetDiseases[0],
                    period = RecordPeriod.Year(PREVIEW_YEAR),
                    hospitalName = PREVIEW_HOSPITAL,
                    treatment = TreatmentStatus.IN_TREATMENT,
                ),
                DiseaseRecord(diseaseName = PresetDiseases[1], isHospitalUnknown = true),
            ),
        expandedDiseases = setOf(PresetDiseases[1]),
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
