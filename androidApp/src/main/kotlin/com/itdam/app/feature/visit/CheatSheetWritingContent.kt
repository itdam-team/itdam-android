package com.itdam.app.feature.visit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamAddButton
import com.itdam.app.designsystem.component.ItdamAddButtonColor
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.BloodSugarTiming
import com.itdam.app.domain.rule.VisitMemoLimits
import com.itdam.app.domain.rule.VitalsInputProblem
import com.itdam.app.domain.rule.isMemoItemClearVisible

/** 03-05 미리 적는 상태에서 사용자가 누르고 적는 일 묶음 */
internal class CheatSheetWritingActions(
    val onChangeItem: (MemoItemTarget, String) -> Unit,
    val onAddItem: (MemoSection) -> Unit,
    val onClearItem: (MemoItemTarget) -> Unit,
    val onFocused: () -> Unit,
    val onChangeSystolic: (String) -> Unit,
    val onChangeDiastolic: (String) -> Unit,
    val onChangeBloodSugar: (String) -> Unit,
    val onToggleBloodSugarTiming: (BloodSugarTiming) -> Unit,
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
            BloodPressureSection(uiState = uiState, actions = actions)
        }
        if (uiState.showsBloodSugar) {
            Spacer(modifier = Modifier.height(spacing.lg))
            BloodSugarSection(uiState = uiState, actions = actions)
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

/** 혈압 칸, 수축기 · 이완기를 한 줄에 */
@Composable
private fun BloodPressureSection(
    uiState: CheatSheetUiState,
    actions: CheatSheetWritingActions,
) {
    val spacing = ItdamTheme.spacing
    Column {
        VitalsLabel(text = BLOOD_PRESSURE_LABEL)
        Spacer(modifier = Modifier.height(spacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            VitalsField(
                value = uiState.systolicText,
                onValueChange = actions.onChangeSystolic,
                placeholder = SYSTOLIC_PLACEHOLDER,
                unit = BLOOD_PRESSURE_UNIT,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            VitalsField(
                value = uiState.diastolicText,
                onValueChange = actions.onChangeDiastolic,
                placeholder = DIASTOLIC_PLACEHOLDER,
                unit = BLOOD_PRESSURE_UNIT,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
        }
    }
}

/** 혈당 칸, 공복 / 식후 칩과 혈당 수치 (03-09 High fi 혈당 블록과 같은 모양) */
@Composable
private fun BloodSugarSection(
    uiState: CheatSheetUiState,
    actions: CheatSheetWritingActions,
) {
    val spacing = ItdamTheme.spacing
    Column {
        VitalsLabel(text = BLOOD_SUGAR_LABEL)
        // 03-09 High fi 이름표와 칩 사이 6을 디자인 시스템 sm으로 맞춤
        Spacer(modifier = Modifier.height(spacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            BloodSugarTiming.entries.forEach { timing ->
                ItdamChip(
                    text = timing.label(),
                    selected = uiState.bloodSugarTiming == timing,
                    onClick = { actions.onToggleBloodSugarTiming(timing) },
                )
            }
        }
        Spacer(modifier = Modifier.height(spacing.md))
        VitalsField(
            value = uiState.bloodSugarText,
            onValueChange = actions.onChangeBloodSugar,
            placeholder = BLOOD_SUGAR_PLACEHOLDER,
            unit = BLOOD_SUGAR_UNIT,
        )
    }
}

@Composable
private fun VitalsLabel(text: String) {
    // High fi 이름표 #555555를 가장 가까운 textSecondary로 맞춤
    Text(text = text, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
}

/** 숫자 칸, 오른쪽에 단위 */
@Composable
private fun VitalsField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    ItdamTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        trailing = { Text(text = unit, style = ItdamTheme.typography.medium16, color = ItdamTheme.colors.textTertiary) },
        modifier = modifier,
    )
}

/** 미리 적는 상태의 아래 버튼, 수치 칸 때문에 저장할 수 없으면 버튼 위에 이유 한 줄 */
@Composable
internal fun CheatSheetSaveBar(
    uiState: CheatSheetUiState,
    onSave: () -> Unit,
) {
    Column {
        uiState.vitalsProblem?.let { problem ->
            Text(
                text = problem.text(),
                style = ItdamTheme.typography.medium12,
                color = ItdamTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ItdamTheme.spacing.xl),
            )
        }
        ItdamBottomButton(text = SAVE, onClick = onSave, enabled = uiState.canSave)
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

private fun BloodSugarTiming.label(): String =
    when (this) {
        BloodSugarTiming.FASTING -> FASTING_LABEL
        BloodSugarTiming.AFTER_MEAL -> AFTER_MEAL_LABEL
    }

private fun VitalsInputProblem.text(): String =
    when (this) {
        VitalsInputProblem.BLOOD_PRESSURE_INCOMPLETE -> {
            BLOOD_PRESSURE_INCOMPLETE_TEXT
        }

        VitalsInputProblem.BLOOD_PRESSURE_OUT_OF_RANGE -> {
            "$SYSTOLIC_RANGE_PREFIX${VisitMemoLimits.SYSTOLIC_MIN}$RANGE_DASH${VisitMemoLimits.SYSTOLIC_MAX}$RANGE_JOIN" +
                "$DIASTOLIC_RANGE_PREFIX${VisitMemoLimits.DIASTOLIC_MIN}$RANGE_DASH${VisitMemoLimits.DIASTOLIC_MAX}$RANGE_SUFFIX"
        }

        VitalsInputProblem.BLOOD_SUGAR_OUT_OF_RANGE -> {
            "$BLOOD_SUGAR_RANGE_PREFIX${VisitMemoLimits.BLOOD_SUGAR_MIN}$RANGE_DASH${VisitMemoLimits.BLOOD_SUGAR_MAX}$RANGE_SUFFIX"
        }
    }

private const val WRITING_HEADLINE = "진료 전 질문/메모를 작성해주세요"
private const val QUESTION_LABEL = "질문"
private const val NOTE_LABEL = "메모"
private const val QUESTION_PLACEHOLDER = "질문 예) 공복에 약 먹어도 되나요?"
private const val NOTE_PLACEHOLDER = "증상 내용 예)어지러움, 설사"
private const val ADD_ITEM = "추가하기"
private const val BLOOD_PRESSURE_LABEL = "혈압"
private const val SYSTOLIC_PLACEHOLDER = "수축기"
private const val DIASTOLIC_PLACEHOLDER = "이완기"
private const val BLOOD_PRESSURE_UNIT = "mmHg"
private const val BLOOD_SUGAR_LABEL = "혈당"
private const val BLOOD_SUGAR_PLACEHOLDER = "혈당 수치"
private const val BLOOD_SUGAR_UNIT = "mg/dL"
private const val FASTING_LABEL = "공복"
private const val AFTER_MEAL_LABEL = "식후"
private const val SAVE = "저장하기"

// 임시 - 한도 안내 · 수치 안내 문구 정해지면 교체
private const val QUESTION_LIMIT_PREFIX = "질문은 "
private const val NOTE_LIMIT_PREFIX = "메모는 "
private const val LIMIT_SUFFIX = "개까지 적을 수 있어요"
private const val BLOOD_PRESSURE_INCOMPLETE_TEXT = "수축기와 이완기를 모두 적어 주세요"
private const val SYSTOLIC_RANGE_PREFIX = "수축기는 "
private const val DIASTOLIC_RANGE_PREFIX = "이완기는 "
private const val BLOOD_SUGAR_RANGE_PREFIX = "혈당은 "
private const val RANGE_DASH = "~"
private const val RANGE_JOIN = ", "
private const val RANGE_SUFFIX = " 사이로 적어 주세요"
