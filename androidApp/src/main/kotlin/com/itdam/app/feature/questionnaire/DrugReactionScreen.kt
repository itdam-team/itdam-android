package com.itdam.app.feature.questionnaire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-07 약 반응 2/4, [있어요]면 약 이름과 증상을 적어 기록 카드로 추가
 * [다음으로]는 처음이면 01-13 · 수정이면 01-04, [건너뛰기]는 뒤 번호의 미응답 항목으로 이동
 */
@Composable
internal fun DrugReactionScreen(
    editing: Boolean,
    onSaved: () -> Unit,
    onSkipped: (QuestionnaireItem?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DrugReactionViewModel = koinViewModel(),
) {
    RecordAnswerScreen(
        viewModel = viewModel,
        editing = editing,
        texts = DrugReactionTexts,
        cardText = DrugReactionCardText,
        fields = { draft, onDraftChange, _ -> DrugReactionFields(draft = draft, onDraftChange = onDraftChange) },
        onSaved = onSaved,
        onSkipped = onSkipped,
        onBack = onBack,
        modifier = modifier,
    )
}

/** 약 이름 칸과 증상 칸, 약 이름은 비워 둘 수 있음 */
@Composable
private fun DrugReactionFields(
    draft: RecordDraft,
    onDraftChange: (RecordDraft) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        ItdamTextField(
            value = draft.secondary,
            onValueChange = { onDraftChange(draft.copy(secondary = it)) },
            placeholder = DRUG_NAME_PLACEHOLDER,
            modifier = Modifier.fillMaxWidth(),
        )
        ItdamTextField(
            value = draft.primary,
            onValueChange = { onDraftChange(draft.copy(primary = it)) },
            placeholder = SYMPTOM_PLACEHOLDER,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val DrugReactionTexts =
    RecordAnswerTexts(
        stepTitle = QuestionnaireItem.DRUG_REACTION.stepTitle,
        question = "약이나 주사, 조영제를 사용한 뒤\n불편한 증상이 있었나요?",
        guide = "설사나 어지러움 등 겪었던 증상을 모두 적어 주세요.",
        addButton = "약 반응 기록 추가",
    )

/** 카드 제목은 약 이름, 약 이름을 비워 두었으면 증상을 제목으로 씀 */
private val DrugReactionCardText =
    RecordCardText(
        title = { it.secondary.ifEmpty { it.primary } },
        subtitle = { draft -> draft.primary.takeIf { draft.secondary.isNotEmpty() } },
    )

private const val DRUG_NAME_PLACEHOLDER = "약 이름을 알려주세요"
private const val SYMPTOM_PLACEHOLDER = "어떤 증상이 있으셨나요? 예) 어지러움, 설사"

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_DRUG_NAME = "CT 조영제"
private const val PREVIEW_SYMPTOM = "어지러움"

private val PreviewUiState =
    RecordAnswerUiState(
        loadState = LoadState.Loaded,
        presence = PresenceAnswer.YES,
        records = listOf(RecordDraft(primary = PREVIEW_SYMPTOM, secondary = PREVIEW_DRUG_NAME)),
        newDraft = RecordDraft(primary = PREVIEW_SYMPTOM),
    )

@Composable
private fun DrugReactionPreviewContent() {
    ItdamTheme {
        RecordAnswerScreen(
            uiState = PreviewUiState,
            actions = PreviewRecordAnswerActions,
            texts = DrugReactionTexts,
            cardText = DrugReactionCardText,
            fields = { draft, onDraftChange, _ -> DrugReactionFields(draft = draft, onDraftChange = onDraftChange) },
            toastHostState = SnackbarHostState(),
        )
    }
}

@Preview
@Composable
private fun DrugReactionScreenPreview() {
    DrugReactionPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun DrugReactionScreenLargeFontPreview() {
    DrugReactionPreviewContent()
}
