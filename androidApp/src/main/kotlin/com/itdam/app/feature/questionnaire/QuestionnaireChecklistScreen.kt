package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamListRow
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-04 문진 체크리스트, 문진 항목 4개의 상태를 보여 주고 누른 항목 화면으로 이동
 * 작성 완료 항목은 수정으로, 건너뜀 · 미응답 항목은 처음 작성으로 엶 (2026-12-14 사용자 결정)
 * [isAfterSignup]이면 [뒤로]와 시스템 뒤로 가기도 [onFinish]와 같게 건강 카드가 펼쳐진 홈으로 돌아감
 */
@Composable
internal fun QuestionnaireChecklistScreen(
    isAfterSignup: Boolean,
    onItemClick: (item: QuestionnaireItem, editing: Boolean) -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuestionnaireChecklistViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val back = if (isAfterSignup) onFinish else onBack

    // 항목 화면에서 돌아와 이 화면이 다시 그려질 때마다 상태를 새로 불러옴
    LaunchedEffect(viewModel) { viewModel.load() }
    BackHandler(onBack = back)

    QuestionnaireChecklistScreen(
        uiState = uiState,
        onItemClick = { item ->
            val status = (uiState as? QuestionnaireChecklistUiState.Loaded)?.statusOf(item)
            onItemClick(item, status == QuestionnaireItemStatus.COMPLETED)
        },
        onRetry = viewModel::load,
        onBack = back,
        onFinish = onFinish,
        modifier = modifier,
    )
}

@Composable
private fun QuestionnaireChecklistScreen(
    uiState: QuestionnaireChecklistUiState,
    onItemClick: (QuestionnaireItem) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasUnanswered = (uiState as? QuestionnaireChecklistUiState.Loaded)?.hasUnanswered ?: true
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = onBack) },
        bottomBar = {
            ItdamBottomButton(
                text = if (hasUnanswered) FINISH_LATER else GO_HOME,
                onClick = onFinish,
                type = ItdamButtonType.Secondary,
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState) {
            QuestionnaireChecklistUiState.Loading -> {
                ItdamLoadingPlaceholder(modifier = contentModifier)
            }

            QuestionnaireChecklistUiState.LoadFailed -> {
                ItdamLoadError(onRetry = onRetry, modifier = contentModifier)
            }

            is QuestionnaireChecklistUiState.Loaded -> {
                ChecklistContent(uiState = uiState, onItemClick = onItemClick, modifier = contentModifier)
            }
        }
    }
}

@Composable
private fun ChecklistContent(
    uiState: QuestionnaireChecklistUiState.Loaded,
    onItemClick: (QuestionnaireItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        Text(text = GUIDE, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textPrimary)
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
            QuestionnaireItem.entries.forEach { item ->
                ItdamListRow(
                    title = item.numberedName,
                    subtitle = uiState.statusOf(item).label,
                    onClick = { onItemClick(item) },
                    showsArrow = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private const val TITLE = "체크리스트"
private const val GUIDE = "건강 관리를 위해 알려 주세요.\n나중에 다시 입력할 수 있어요."
private const val FINISH_LATER = "나중에 마저 입력하기"
private const val GO_HOME = "홈으로"

private const val LARGE_FONT_SCALE = 2f

private val previewStatuses =
    mapOf(
        QuestionnaireItem.DIAGNOSED_DISEASE to QuestionnaireItemStatus.COMPLETED,
        QuestionnaireItem.DRUG_REACTION to QuestionnaireItemStatus.SKIPPED,
    )

@Preview
@Composable
private fun QuestionnaireChecklistScreenPreview() {
    ItdamTheme {
        QuestionnaireChecklistScreen(
            uiState = QuestionnaireChecklistUiState.Loaded(previewStatuses),
            onItemClick = {},
            onRetry = {},
            onBack = {},
            onFinish = {},
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun QuestionnaireChecklistScreenLargeFontPreview() {
    ItdamTheme {
        QuestionnaireChecklistScreen(
            uiState = QuestionnaireChecklistUiState.Loaded(previewStatuses),
            onItemClick = {},
            onRetry = {},
            onBack = {},
            onFinish = {},
        )
    }
}
