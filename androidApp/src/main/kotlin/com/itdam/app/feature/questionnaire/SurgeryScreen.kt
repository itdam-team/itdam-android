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
import com.itdam.app.domain.model.RecordPeriod
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-08 수술 3/4, [있어요]면 수술 이름과 연도를 적어 기록 카드로 추가
 * [다음으로]는 01-09 입원, [건너뛰기]는 3번 항목 전체를 건너뛰고 뒤 번호의 미응답 항목으로 이동
 */
@Composable
internal fun SurgeryScreen(
    onSaved: () -> Unit,
    onSkipped: (QuestionnaireItem?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SurgeryViewModel = koinViewModel(),
) {
    RecordAnswerScreen(
        viewModel = viewModel,
        texts = SurgeryTexts,
        cardText = SurgeryCardText,
        fields = { draft, onDraftChange, onOpenPeriodPicker ->
            SurgeryFields(draft = draft, onDraftChange = onDraftChange, onOpenPeriodPicker = onOpenPeriodPicker)
        },
        onSaved = onSaved,
        onSkipped = onSkipped,
        onBack = onBack,
        modifier = modifier,
    )
}

/** 수술 이름 칸과 수술 연도 칸, 연도는 01-11 시트로 고름 */
@Composable
private fun SurgeryFields(
    draft: RecordDraft,
    onDraftChange: (RecordDraft) -> Unit,
    onOpenPeriodPicker: () -> Unit,
) {
    // High fi 입력 칸 사이 16 ~ 19를 lg로 맞춤
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
        ItdamTextField(
            value = draft.primary,
            onValueChange = { onDraftChange(draft.copy(primary = it)) },
            placeholder = NAME_PLACEHOLDER,
            modifier = Modifier.fillMaxWidth(),
        )
        PeriodField(
            period = draft.period,
            placeholder = PERIOD_PLACEHOLDER,
            onClick = onOpenPeriodPicker,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val SurgeryTexts =
    RecordAnswerTexts(
        stepTitle = QuestionnaireItem.SURGERY_HOSPITALIZATION.stepTitle,
        question = "수술을 받은 적이 있나요?",
        sectionLabel = "수술 이력",
        periodTitle = PERIOD_PLACEHOLDER,
    )

/** 카드 제목은 수술 이름, 정보 태그는 수술 연도 */
private val SurgeryCardText =
    RecordCardText(
        title = { it.primary },
        tags = { listOfNotNull(it.period?.displayText) },
    )

private const val NAME_PLACEHOLDER = "수술 이름"
private const val PERIOD_PLACEHOLDER = "수술 연도"

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_NAME = "맹장 수술"
private const val PREVIEW_YEAR = 2024

private val PreviewUiState =
    RecordAnswerUiState(
        loadState = LoadState.Loaded,
        presence = PresenceAnswer.YES,
        records = listOf(RecordDraft(primary = PREVIEW_NAME, period = RecordPeriod.Year(PREVIEW_YEAR))),
    )

@Composable
private fun SurgeryPreviewContent() {
    ItdamTheme {
        RecordAnswerScreen(
            uiState = PreviewUiState,
            actions = PreviewRecordAnswerActions,
            texts = SurgeryTexts,
            cardText = SurgeryCardText,
            fields = { draft, onDraftChange, onOpenPeriodPicker ->
                SurgeryFields(draft = draft, onDraftChange = onDraftChange, onOpenPeriodPicker = onOpenPeriodPicker)
            },
            toastHostState = SnackbarHostState(),
        )
    }
}

@Preview
@Composable
private fun SurgeryScreenPreview() {
    SurgeryPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun SurgeryScreenLargeFontPreview() {
    SurgeryPreviewContent()
}
