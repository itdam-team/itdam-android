package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.R
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.pressColorClickable
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.QuestionnaireItem
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-13 단계 완료, 문진 항목을 처음 마친 뒤 캐릭터 그림과 완료 문구, 다음 미응답 항목을 보여 줌
 * 아래 버튼은 위에 파란 [이어서 작성], 아래에 회색 [체크리스트로 돌아가기]를 꽉 찬 폭으로 쌓고, 미응답 항목이 없으면 [체크리스트로 돌아가기]만 보임
 * High fi는 두 버튼이 한 줄이지만 [이어서 작성] 글자가 길어 단어 중간에서 꺾여 위아래로 둠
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
                StepDoneContent(finishedItem = finishedItem, modifier = contentModifier)
            }
        }
    }
}

// 그림과 제목을 버튼 위 공간의 세로 가운데에 두고, 글자가 커서 넘치면 스크롤
@Composable
private fun StepDoneContent(
    finishedItem: QuestionnaireItem,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .heightIn(min = maxHeight)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
            Image(
                painter = painterResource(R.drawable.img_doctor_done),
                // 꾸미는 그림이라 화면 읽기에서 건너뜀
                contentDescription = null,
            )
            // High fi 26, 간격 토큰에 맞는 값이 없어 xl + xs로 맞춤
            Spacer(modifier = Modifier.height(ItdamTheme.spacing.xl + ItdamTheme.spacing.xs))
            Text(
                text = finishedItem.doneTitle,
                style = ItdamTheme.typography.semiBold20,
                color = ItdamTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(ItdamTheme.spacing.sm))
            Text(
                text = SAVED_GUIDE,
                style = ItdamTheme.typography.medium14,
                color = ItdamTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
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
    // 위치와 여백은 ItdamBottomButton과 같게 시스템 내비게이션 바 위, 좌우 xl, 아래 lg
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = ItdamTheme.spacing.xl, end = ItdamTheme.spacing.xl, bottom = ItdamTheme.spacing.lg),
        // High fi 두 버튼 사이 13을 버튼 줄과 같은 md로 맞춤
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        nextItem?.let { item ->
            ItdamButton(text = continueText(item), onClick = { onContinue(item) }, modifier = Modifier.fillMaxWidth())
        }
        BackToChecklistButton(onClick = onBackToChecklist)
    }
}

/** [체크리스트로 돌아가기], 버튼 줄의 [건너뛰기]와 같은 옅은 회색 바탕 · 회색 글자 (High fi 단계 완료 기준) */
@Composable
private fun BackToChecklistButton(onClick: () -> Unit) {
    val colors = ItdamTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchSize)
                .pressColorClickable(
                    shape = RoundedCornerShape(ItdamTheme.radius.md),
                    color = colors.bgCanvas,
                    pressedColor = colors.bgSurfaceSubtle,
                    onClick = onClick,
                    interactionSource = interactionSource,
                ).padding(ItdamTheme.spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = BACK_TO_CHECKLIST,
            style = ItdamTheme.typography.semiBold16,
            color = if (isPressed) colors.textSecondary else colors.textTertiary,
        )
    }
}

/** 01-13 제목, 지금 먹는 약은 약을 등록하는 항목이라 끝말이 다름 */
private val QuestionnaireItem.doneTitle: String
    get() =
        when (this) {
            QuestionnaireItem.DIAGNOSED_DISEASE -> "진단받은 병 작성 완료!"
            QuestionnaireItem.DRUG_REACTION -> "약 반응 작성 완료!"
            QuestionnaireItem.SURGERY_HOSPITALIZATION -> "수술·입원 경험 작성 완료!"
            QuestionnaireItem.CURRENT_MEDICATION -> "지금 먹는 약 등록 완료!"
        }

private fun continueText(item: QuestionnaireItem): String = "다음 스텝 (${item.checklistName}) 이어서 작성"

private const val SAVED_GUIDE = "잇담이 건강카드에 저장해둘게요"
private const val BACK_TO_CHECKLIST = "체크리스트로 돌아가기"

private const val LARGE_FONT_SCALE = 2f

@Preview
@Composable
private fun QuestionnaireStepDoneScreenPreview() {
    ItdamTheme {
        QuestionnaireStepDoneScreen(
            finishedItem = QuestionnaireItem.DIAGNOSED_DISEASE,
            uiState = QuestionnaireStepDoneUiState.Loaded(nextItem = QuestionnaireItem.DRUG_REACTION),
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
            uiState = QuestionnaireStepDoneUiState.Loaded(nextItem = QuestionnaireItem.DRUG_REACTION),
            onContinue = {},
            onBackToChecklist = {},
            onRetry = {},
        )
    }
}
