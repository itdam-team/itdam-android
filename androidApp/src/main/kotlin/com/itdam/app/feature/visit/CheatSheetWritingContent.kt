package com.itdam.app.feature.visit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.itdam.app.designsystem.component.ItdamAddButton
import com.itdam.app.designsystem.component.ItdamAddButtonColor
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.rule.VisitMemoLimits
import com.itdam.app.domain.rule.isMemoItemClearVisible
import com.itdam.app.feature.draft.DraftRestoredNotice

/** 03-05 미리 적는 상태에서 사용자가 누르고 적는 일 묶음 */
internal class CheatSheetWritingActions(
    val onChangeItem: (MemoItemTarget, String) -> Unit,
    val onAddItem: (MemoSection) -> Unit,
    val onClearItem: (MemoItemTarget) -> Unit,
    val onFocused: () -> Unit,
    val onChangeVitals: ((VitalsInput) -> VitalsInput) -> Unit,
    val onSave: () -> Unit,
)

/**
 * 03-05 미리 적는 상태, 질문 · 메모를 항목마다 칸 하나에 적고 고른 병에 따라 혈압 · 혈당 칸 표시
 * 모양은 High fi 진료 메모 작성
 */
@Composable
internal fun CheatSheetWritingContent(
    uiState: CheatSheetUiState,
    actions: CheatSheetWritingActions,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl),
    ) {
        // High fi 머리글과 제목 사이 19, 제목과 칸 사이 20을 디자인 시스템 xl로 맞춤
        Spacer(modifier = Modifier.height(spacing.xl))
        Text(
            text = WRITING_HEADLINE,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        if (uiState.isDraftRestored) DraftRestoredNotice(modifier = Modifier.padding(top = spacing.sm))
        Spacer(modifier = Modifier.height(spacing.xl))
        MemoItemSection(
            section = MemoSection.QUESTION,
            texts = uiState.questions,
            canAdd = uiState.canAddQuestion,
            focusTarget = uiState.focusTarget,
            actions = actions,
        )
        // High fi 구역 사이 15를 디자인 시스템 lg로 맞춤
        Spacer(modifier = Modifier.height(spacing.lg))
        MemoItemSection(
            section = MemoSection.NOTE,
            texts = uiState.notes.map { it.text },
            canAdd = uiState.canAddNote,
            focusTarget = uiState.focusTarget,
            actions = actions,
        )
        if (uiState.showsBloodPressure) {
            Spacer(modifier = Modifier.height(spacing.lg))
            BloodPressureFields(vitals = uiState.vitals, onChange = actions.onChangeVitals)
        }
        if (uiState.showsBloodSugar) {
            Spacer(modifier = Modifier.height(spacing.lg))
            BloodSugarFields(vitals = uiState.vitals, onChange = actions.onChangeVitals)
        }
        Spacer(modifier = Modifier.height(spacing.xl))
    }
}

/** 질문 또는 메모 구역, 이름표 · 칸마다 입력 칸 · [+ 추가하기] */
@Composable
private fun MemoItemSection(
    section: MemoSection,
    texts: List<String>,
    canAdd: Boolean,
    focusTarget: MemoItemTarget?,
    actions: CheatSheetWritingActions,
) {
    val spacing = ItdamTheme.spacing
    val focusRequesters = remember(texts.size) { List(texts.size) { FocusRequester() } }
    LaunchedEffect(focusTarget, focusRequesters) {
        if (focusTarget?.section == section) {
            focusRequesters.getOrNull(focusTarget.index)?.requestFocus()
            actions.onFocused()
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = section.label(), style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textTertiary)
        Spacer(modifier = Modifier.height(spacing.sm))
        // High fi 칸 사이 16
        Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
            texts.forEachIndexed { index, text ->
                val target = MemoItemTarget(section, index)
                ItdamTextField(
                    value = text,
                    onValueChange = { actions.onChangeItem(target, it) },
                    placeholder = section.placeholder(),
                    singleLine = false,
                    clearVisible = isMemoItemClearVisible(texts.size, text),
                    onClear = { actions.onClearItem(target) },
                    focusRequester = focusRequesters[index],
                )
            }
        }
        Spacer(modifier = Modifier.height(spacing.lg))
        ItdamAddButton(
            text = ADD_ITEM,
            onClick = { actions.onAddItem(section) },
            enabled = canAdd,
            color = ItdamAddButtonColor.Inverse,
            modifier = Modifier.align(Alignment.End),
        )
        if (!canAdd) {
            Text(
                text = section.limitText(),
                style = ItdamTheme.typography.medium12,
                color = ItdamTheme.colors.textTertiary,
                textAlign = TextAlign.End,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = spacing.xs),
            )
        }
    }
}

private fun MemoSection.label(): String =
    when (this) {
        MemoSection.QUESTION -> QUESTION_LABEL
        MemoSection.NOTE -> NOTE_LABEL
    }

private fun MemoSection.placeholder(): String =
    when (this) {
        MemoSection.QUESTION -> QUESTION_PLACEHOLDER
        MemoSection.NOTE -> NOTE_PLACEHOLDER
    }

private fun MemoSection.limitText(): String =
    when (this) {
        MemoSection.QUESTION -> "$QUESTION_LIMIT_PREFIX${VisitMemoLimits.MAX_ITEMS}$LIMIT_SUFFIX"
        MemoSection.NOTE -> "$NOTE_LIMIT_PREFIX${VisitMemoLimits.MAX_ITEMS}$LIMIT_SUFFIX"
    }

private const val WRITING_HEADLINE = "진료 전 질문/메모를 작성해주세요"
private const val QUESTION_LABEL = "질문"
private const val NOTE_LABEL = "메모"
private const val QUESTION_PLACEHOLDER = "질문 예) 공복에 약 먹어도 되나요?"
private const val NOTE_PLACEHOLDER = "증상 내용 예)어지러움, 설사"
private const val ADD_ITEM = "추가하기"

// 임시 - 한도 안내 문구 정해지면 교체
private const val QUESTION_LIMIT_PREFIX = "질문은 "
private const val NOTE_LIMIT_PREFIX = "메모는 "
private const val LIMIT_SUFFIX = "개까지 적을 수 있어요"
