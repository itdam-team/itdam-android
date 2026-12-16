package com.itdam.app.feature.questionnaire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordPeriod
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-10 의료기구 3/4, [있어요]면 종류 · 넣은 연도 · 비고를 적어 기록 카드로 추가
 * [다음으로]는 처음이면 01-13 · 수정이면 01-04, [건너뛰기]는 3번 항목 전체를 건너뛰고 뒤 번호의 미응답 항목으로 이동
 */
@Composable
internal fun MedicalDeviceScreen(
    onSaved: () -> Unit,
    onSkipped: (QuestionnaireItem?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MedicalDeviceViewModel = koinViewModel(),
) {
    RecordAnswerScreen(
        viewModel = viewModel,
        texts = MedicalDeviceTexts,
        cardText = MedicalDeviceCardText,
        fields = { draft, onDraftChange, onOpenPeriodPicker ->
            MedicalDeviceFields(draft = draft, onDraftChange = onDraftChange, onOpenPeriodPicker = onOpenPeriodPicker)
        },
        onSaved = onSaved,
        onSkipped = onSkipped,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * 종류 칸과 종류 칩, 넣은 연도 칸, 비고 칸
 * 칩을 누르면 종류 칸에 그 이름이 들어가고 칸과 같은 칩은 골라진 모양, 없는 종류는 직접 적음
 * 펼친 카드에도 같은 칸을 둠 (2026-12-14 사용자 결정)
 */
@Composable
private fun MedicalDeviceFields(
    draft: RecordDraft,
    onDraftChange: (RecordDraft) -> Unit,
    onOpenPeriodPicker: () -> Unit,
) {
    // High fi 입력 칸 사이 16 ~ 19를 lg로 맞춤
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
        ItdamTextField(
            value = draft.primary,
            onValueChange = { onDraftChange(draft.copy(primary = it)) },
            placeholder = TYPE_PLACEHOLDER,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            DeviceTypes.forEach { type ->
                ItdamChip(
                    text = type,
                    selected = draft.primary == type,
                    role = Role.RadioButton,
                    onClick = { onDraftChange(draft.copy(primary = type)) },
                )
            }
        }
        PeriodField(
            period = draft.period,
            placeholder = PERIOD_PLACEHOLDER,
            onClick = onOpenPeriodPicker,
            label = PERIOD_LABEL,
            modifier = Modifier.fillMaxWidth(),
        )
        ItdamTextField(
            value = draft.secondary,
            onValueChange = { onDraftChange(draft.copy(secondary = it)) },
            placeholder = NOTE_PLACEHOLDER,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val MedicalDeviceTexts =
    RecordAnswerTexts(
        stepTitle = QuestionnaireItem.SURGERY_HOSPITALIZATION.stepTitle,
        question = "몸 안에 넣은 의료기구가 있나요?",
        sectionLabel = "의료기구",
        periodTitle = PERIOD_LABEL,
    )

/** 카드 제목은 종류, 정보 태그는 연도와 비고 중 적은 것 (2026-12-14 사용자 결정) */
private val MedicalDeviceCardText =
    RecordCardText(
        title = { it.primary },
        tags = { draft -> listOfNotNull(draft.period?.displayText, draft.secondary.ifEmpty { null }) },
    )

/** 종류 칩, 화면정의서의 순서대로 둠 */
private val DeviceTypes = listOf("스텐트", "심박동기", "인공관절", "인공판막")

private const val TYPE_PLACEHOLDER = "의료기구 이름"
private const val PERIOD_LABEL = "넣은 연도"
private const val PERIOD_PLACEHOLDER = "연도 고르기"
private const val NOTE_PLACEHOLDER = "비고 (예: 무릎 인공관절 / 다리 스텐트 등)"

private const val LARGE_FONT_SCALE = 2f

private val PreviewUiState =
    RecordAnswerUiState(
        loadState = LoadState.Loaded,
        presence = PresenceAnswer.YES,
        records = listOf(RecordDraft(primary = DeviceTypes[0], period = RecordPeriod.FiveToTenYears)),
    )

@Composable
private fun MedicalDevicePreviewContent() {
    ItdamTheme {
        RecordAnswerScreen(
            uiState = PreviewUiState,
            actions = PreviewRecordAnswerActions,
            texts = MedicalDeviceTexts,
            cardText = MedicalDeviceCardText,
            fields = { draft, onDraftChange, onOpenPeriodPicker ->
                MedicalDeviceFields(draft = draft, onDraftChange = onDraftChange, onOpenPeriodPicker = onOpenPeriodPicker)
            },
            toastHostState = SnackbarHostState(),
        )
    }
}

@Preview
@Composable
private fun MedicalDeviceScreenPreview() {
    MedicalDevicePreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun MedicalDeviceScreenLargeFontPreview() {
    MedicalDevicePreviewContent()
}
