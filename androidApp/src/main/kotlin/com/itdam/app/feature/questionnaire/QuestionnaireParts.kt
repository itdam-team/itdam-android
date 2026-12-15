package com.itdam.app.feature.questionnaire

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamChoiceGroup
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.PreviewWindowInsets
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.PresenceAnswer

/** 문진 항목 화면의 질문과 그 아래 안내 글, 질문은 화면 읽기의 제목으로 읽힘 */
@Composable
internal fun QuestionHeader(
    question: String,
    modifier: Modifier = Modifier,
    guide: String? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
        Text(
            text = question,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        guide?.let { Text(text = it, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary) }
    }
}

/** "있나요?" 질문의 선택 버튼 묶음, [options] 중 하나만 고름 */
@Composable
internal fun PresenceChoice(
    selected: PresenceAnswer?,
    onSelect: (PresenceAnswer) -> Unit,
    modifier: Modifier = Modifier,
    options: List<PresenceAnswer> = YesNoOptions,
) {
    ItdamChoiceGroup(
        options = options,
        selected = selected,
        onSelect = onSelect,
        label = { it.label },
        modifier = modifier,
    )
}

/**
 * 문진 항목 화면 아래의 [건너뛰기] · [다음으로] 버튼 줄
 * [blockedReason]이 있으면 버튼 위에 [다음으로]를 누를 수 없는 이유 한 줄을 계속 보여 줌
 */
@Composable
internal fun QuestionnaireBottomButtons(
    onSkip: () -> Unit,
    onNext: () -> Unit,
    nextEnabled: Boolean,
    modifier: Modifier = Modifier,
    skipEnabled: Boolean = true,
    blockedReason: String? = null,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                // ItdamBottomButton과 같은 바깥 여백
                .padding(start = ItdamTheme.spacing.xl, end = ItdamTheme.spacing.xl, bottom = ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        blockedReason?.let { Text(text = it, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary) }
        Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
            ItdamButton(text = SKIP, onClick = onSkip, type = ItdamButtonType.Secondary, enabled = skipEnabled)
            ItdamButton(
                text = NEXT,
                onClick = onNext,
                enabled = nextEnabled,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
        }
    }
}

/** 기록 카드 목록 위 이름표, 예: "등록된 입원 기록" */
@Composable
internal fun RecordsLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text = text, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary, modifier = modifier)
}

/** 기록이나 약 묶음 삭제 확인 팝업, [삭제]를 누르면 [onDelete], [취소]나 바깥은 팝업만 닫음 */
@Composable
internal fun DeleteConfirmDialog(
    title: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    ItdamDialog(onDismiss = onDismiss, title = title) {
        DeleteConfirmButtons(onCancel = onDismiss, onDelete = onDelete)
    }
}

/** 삭제 확인 팝업의 [취소] · [삭제], 팝업 Preview에서도 씀 */
@Composable
internal fun RowScope.DeleteConfirmButtons(
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    ItdamButton(
        text = CANCEL,
        onClick = onCancel,
        type = ItdamButtonType.Secondary,
        modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
    )
    ItdamButton(text = DELETE, onClick = onDelete, modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
}

/** 01-05 · 01-07 ~ 01-10의 선택 버튼 두 개 */
private val YesNoOptions = listOf(PresenceAnswer.YES, PresenceAnswer.NO)

private const val SKIP = "건너뛰기"
private const val NEXT = "다음으로"
private const val CANCEL = "취소"
private const val DELETE = "삭제"

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_QUESTION = "진단받은 병이 있나요?"
private const val PREVIEW_GUIDE = "예전에 진단받았던 병도 포함해 주세요."
private const val PREVIEW_REASON = "기록을 하나 이상 추가하거나 [없어요]를 골라 주세요"

@Composable
private fun QuestionnairePartsPreviewContent() {
    ItdamTheme {
        Column(
            modifier = Modifier.background(ItdamTheme.colors.bgSurface),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
        ) {
            Column(
                modifier = Modifier.padding(ItdamTheme.spacing.xl),
                verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
            ) {
                QuestionHeader(question = PREVIEW_QUESTION, guide = PREVIEW_GUIDE)
                PresenceChoice(selected = PresenceAnswer.YES, onSelect = {})
            }
            QuestionnaireBottomButtons(onSkip = {}, onNext = {}, nextEnabled = true, windowInsets = PreviewWindowInsets)
            QuestionnaireBottomButtons(
                onSkip = {},
                onNext = {},
                nextEnabled = false,
                blockedReason = PREVIEW_REASON,
                windowInsets = PreviewWindowInsets,
            )
        }
    }
}

@Preview
@Composable
private fun QuestionnairePartsPreview() {
    QuestionnairePartsPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun QuestionnairePartsLargeFontPreview() {
    QuestionnairePartsPreviewContent()
}
