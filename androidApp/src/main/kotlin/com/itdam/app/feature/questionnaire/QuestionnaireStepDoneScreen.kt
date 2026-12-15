package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.QuestionnaireItem
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-13 단계 완료, 문진 항목을 처음 마친 뒤 입력 완료 수와 다음 미응답 항목을 보여 줌
 * 미응답 항목이 없으면 [체크리스트로 돌아가기]만 보임
 * 임시 - 화면정의서에 완료 화면 뒤로 규칙 나오면 교체, 시스템 뒤로 가기는 [체크리스트로 돌아가기]와 같은 곳으로 이동
 */
@Composable
internal fun QuestionnaireStepDoneScreen(
    finishedItem: QuestionnaireItem,
    onContinue: (QuestionnaireItem) -> Unit,
    onBackToChecklist: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuestionnaireStepDoneViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel, finishedItem) { viewModel.load(finishedItem) }
    BackHandler(onBack = onBackToChecklist)

    QuestionnaireStepDoneScreen(
        finishedItem = finishedItem,
        uiState = uiState,
        onContinue = onContinue,
        onBackToChecklist = onBackToChecklist,
        onRetry = { viewModel.load(finishedItem) },
        modifier = modifier,
    )
}

@Composable
private fun QuestionnaireStepDoneScreen(
    finishedItem: QuestionnaireItem,
    uiState: QuestionnaireStepDoneUiState,
    onContinue: (QuestionnaireItem) -> Unit,
    onBackToChecklist: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nextItem = (uiState as? QuestionnaireStepDoneUiState.Loaded)?.nextItem
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        bottomBar = {
            StepDoneButtons(nextItem = nextItem, onContinue = onContinue, onBackToChecklist = onBackToChecklist)
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState) {
            QuestionnaireStepDoneUiState.Loading -> {
                ItdamLoadingPlaceholder(modifier = contentModifier)
            }

            QuestionnaireStepDoneUiState.LoadFailed -> {
                ItdamLoadError(onRetry = onRetry, modifier = contentModifier)
            }

            is QuestionnaireStepDoneUiState.Loaded -> {
                StepDoneContent(finishedItem = finishedItem, answeredCount = uiState.answeredCount, modifier = contentModifier)
            }
        }
    }
}

// 제목을 버튼 위 공간의 세로 가운데에 두고, 글자가 커서 넘치면 스크롤 (2026-12-14 사용자 결정)
@Composable
private fun StepDoneContent(
    finishedItem: QuestionnaireItem,
    answeredCount: Int,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
        ) {
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
            Text(
                text = finishedItem.doneTitle + DONE_SUFFIX,
                style = ItdamTheme.typography.semiBold24,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = answeredCountText(answeredCount),
                style = ItdamTheme.typography.regular14,
                color = ItdamTheme.colors.textSecondary,
            )
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        }
    }
}

@Composable
private fun StepDoneButtons(
    nextItem: QuestionnaireItem?,
    onContinue: (QuestionnaireItem) -> Unit,
    onBackToChecklist: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        nextItem?.let { item ->
            ItdamButton(
                text = continueText(item),
                onClick = { onContinue(item) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ItdamTheme.spacing.xl),
            )
        }
        ItdamBottomButton(text = BACK_TO_CHECKLIST, onClick = onBackToChecklist, type = ItdamButtonType.Secondary)
    }
}

/**
 * 01-13 제목의 항목 이름
 * 임시 - 화면정의서 예시 문구, "과거력"을 체크리스트의 "진단받은 병"과 맞출지 확인 필요
 */
private val QuestionnaireItem.doneTitle: String
    get() =
        when (this) {
            QuestionnaireItem.DIAGNOSED_DISEASE -> "과거력"
            QuestionnaireItem.DRUG_REACTION -> "약 반응"
            QuestionnaireItem.SURGERY_HOSPITALIZATION -> "수술 입원 경험"
            QuestionnaireItem.CURRENT_MEDICATION -> "약 복용"
        }

private fun answeredCountText(answeredCount: Int): String = "${QuestionnaireItem.entries.size}개 항목 중 ${answeredCount}개 입력 완료"

private fun continueText(item: QuestionnaireItem): String = "다음 스텝 (${item.checklistName}) 이어서 작성"

private const val DONE_SUFFIX = "\n작성 완료!"
private const val BACK_TO_CHECKLIST = "체크리스트로 돌아가기"

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_ANSWERED_COUNT = 1

@Preview
@Composable
private fun QuestionnaireStepDoneScreenPreview() {
    ItdamTheme {
        QuestionnaireStepDoneScreen(
            finishedItem = QuestionnaireItem.DIAGNOSED_DISEASE,
            uiState = QuestionnaireStepDoneUiState.Loaded(PREVIEW_ANSWERED_COUNT, QuestionnaireItem.DRUG_REACTION),
            onContinue = {},
            onBackToChecklist = {},
            onRetry = {},
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun QuestionnaireStepDoneScreenLargeFontPreview() {
    ItdamTheme {
        QuestionnaireStepDoneScreen(
            finishedItem = QuestionnaireItem.DIAGNOSED_DISEASE,
            uiState = QuestionnaireStepDoneUiState.Loaded(PREVIEW_ANSWERED_COUNT, QuestionnaireItem.DRUG_REACTION),
            onContinue = {},
            onBackToChecklist = {},
            onRetry = {},
        )
    }
}
