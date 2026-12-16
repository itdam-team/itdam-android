package com.itdam.app.feature.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamStatusTag
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.theme.ItdamPalette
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
            // 미응답이 남아 있으면 항목 작성이 먼저라 흰 버튼, 모두 답하면 [홈으로]가 다음 할 일이라 파란 버튼 (2026-12-16 사용자 결정)
            ItdamBottomButton(
                text = if (hasUnanswered) FINISH_LATER else GO_HOME,
                onClick = onFinish,
                type = if (hasUnanswered) ItdamButtonType.Secondary else ItdamButtonType.Primary,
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
                .padding(all = ItdamTheme.spacing.xl),
    ) {
        Text(
            text = TITLE,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(ItdamTheme.spacing.sm))
        Text(text = GUIDE, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
        // High fi 33, 간격 토큰에 맞는 값이 없어 xl + md로 맞춤
        Spacer(modifier = Modifier.height(ItdamTheme.spacing.xl + ItdamTheme.spacing.md))
        ChecklistCard(uiState = uiState, onItemClick = onItemClick)
    }
}

/** 항목 네 줄을 구분선으로 나눠 담은 테두리 카드 (High fi 체크리스트 기준) */
@Composable
private fun ChecklistCard(
    uiState: QuestionnaireChecklistUiState.Loaded,
    onItemClick: (QuestionnaireItem) -> Unit,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(ItdamTheme.colors.bgSurface, shape)
                .border(BorderWidth, ItdamTheme.colors.borderDefault, shape),
    ) {
        QuestionnaireItem.entries.forEachIndexed { index, item ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = ItdamTheme.spacing.lg),
                    thickness = BorderWidth,
                    color = DividerColor,
                )
            }
            ChecklistRow(item = item, status = uiState.statusOf(item), onClick = { onItemClick(item) })
        }
    }
}

/** 항목 한 줄, 위에 번호 붙은 이름과 오른쪽 연필, 아래에 상태 표시를 두고 줄 전체를 누르면 항목 화면으로 이동 */
@Composable
private fun ChecklistRow(
    item: QuestionnaireItem,
    status: QuestionnaireItemStatus,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(all = ItdamTheme.spacing.lg),
        // High fi 10, 토큰 sm · md의 가운데라 큰 쪽으로 맞춤
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.numberedName,
                style = ItdamTheme.typography.medium16,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            // 줄 전체가 버튼이라 연필은 보이기만 하고 화면 읽기에서 건너뜀
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = null,
                tint = EditIconColor,
                modifier = Modifier.size(EditIconSize),
            )
        }
        ItdamStatusTag(text = status.label, completed = status == QuestionnaireItemStatus.COMPLETED)
    }
}

/** 연필 아이콘 크기, 기록 카드와 같게 High fi 18 × 19를 20으로 맞춤 */
private val EditIconSize = 20.dp

// High fi 구분선 #EEEEEE · 연필 #D3D4DA, 맞는 색 역할이 없어 원색을 씀
private val DividerColor = ItdamPalette.gray200
private val EditIconColor = ItdamPalette.gray300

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
