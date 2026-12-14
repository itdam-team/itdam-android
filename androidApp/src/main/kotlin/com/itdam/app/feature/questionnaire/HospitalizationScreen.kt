package com.itdam.app.feature.questionnaire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordPeriod
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-09 입원 3/4, [있어요]면 입원 이유 · 연도 · 병원을 적어 기록 카드로 추가
 * [다음으로]는 01-10 의료기구, [건너뛰기]는 3번 항목 전체를 건너뛰고 뒤 번호의 미응답 항목으로 이동
 */
@Composable
internal fun HospitalizationScreen(
    editing: Boolean,
    onSaved: () -> Unit,
    onSkipped: (QuestionnaireItem?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HospitalizationViewModel = koinViewModel(),
) {
    RecordAnswerScreen(
        viewModel = viewModel,
        editing = editing,
        texts = HospitalizationTexts,
        cardText = HospitalizationCardText,
        fields = { draft, onDraftChange, onOpenPeriodPicker ->
            HospitalizationFields(draft = draft, onDraftChange = onDraftChange, onOpenPeriodPicker = onOpenPeriodPicker)
        },
        onSaved = onSaved,
        onSkipped = onSkipped,
        onBack = onBack,
        modifier = modifier,
    )
}

/** 입원 이유 칸, 그 아래 입원 연도 칸과 입원 병원 칸을 나란히 둠 */
@Composable
private fun HospitalizationFields(
    draft: RecordDraft,
    onDraftChange: (RecordDraft) -> Unit,
    onOpenPeriodPicker: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        ItdamTextField(
            value = draft.primary,
            onValueChange = { onDraftChange(draft.copy(primary = it)) },
            placeholder = REASON_PLACEHOLDER,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PeriodField(
                period = draft.period,
                placeholder = PERIOD_PLACEHOLDER,
                onClick = onOpenPeriodPicker,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            ItdamTextField(
                value = draft.secondary,
                onValueChange = { onDraftChange(draft.copy(secondary = it)) },
                placeholder = HOSPITAL_PLACEHOLDER,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
        }
    }
}

private val HospitalizationTexts =
    RecordAnswerTexts(
        stepTitle = QuestionnaireItem.SURGERY_HOSPITALIZATION.stepTitle,
        question = "병원에 입원한 적이 있나요?",
        addButton = "입원 기록 추가",
        recordsLabel = "등록된 입원 기록",
    )

/** 카드 제목은 입원 이유, 둘째 줄은 연도와 병원 중 적은 것, 예: "2024년 · 예시병원" */
private val HospitalizationCardText =
    RecordCardText(
        title = { it.primary },
        subtitle = { draft ->
            listOfNotNull(draft.period?.displayText, draft.secondary.ifEmpty { null })
                .joinToString(SUBTITLE_SEPARATOR)
                .ifEmpty { null }
        },
    )

private const val REASON_PLACEHOLDER = "입원 이유"
private const val PERIOD_PLACEHOLDER = "입원 연도"
private const val HOSPITAL_PLACEHOLDER = "입원 병원"
private const val SUBTITLE_SEPARATOR = " · "

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_REASON = "폐렴"
private const val PREVIEW_HOSPITAL = "예시병원"
private const val PREVIEW_YEAR = 2024

private val PreviewUiState =
    RecordAnswerUiState(
        loadState = LoadState.Loaded,
        presence = PresenceAnswer.YES,
        records =
            listOf(
                RecordDraft(primary = PREVIEW_REASON, secondary = PREVIEW_HOSPITAL, period = RecordPeriod.Year(PREVIEW_YEAR)),
            ),
    )

@Composable
private fun HospitalizationPreviewContent() {
    ItdamTheme {
        RecordAnswerScreen(
            uiState = PreviewUiState,
            actions = PreviewRecordAnswerActions,
            texts = HospitalizationTexts,
            cardText = HospitalizationCardText,
            fields = { draft, onDraftChange, onOpenPeriodPicker ->
                HospitalizationFields(draft = draft, onDraftChange = onDraftChange, onOpenPeriodPicker = onOpenPeriodPicker)
            },
            toastHostState = SnackbarHostState(),
        )
    }
}

@Preview
@Composable
private fun HospitalizationScreenPreview() {
    HospitalizationPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun HospitalizationScreenLargeFontPreview() {
    HospitalizationPreviewContent()
}
