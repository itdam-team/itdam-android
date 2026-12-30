package com.itdam.app.feature.visit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.BloodSugarTiming
import com.itdam.app.domain.rule.VisitMemoLimits
import com.itdam.app.domain.rule.VitalsInputProblem

/** 혈압 칸, 수축기 · 이완기를 한 줄에 두고 글자가 커지면 위아래로 (03-05 미리 적는 상태와 03-09 진료 요약 공통) */
@Composable
internal fun BloodPressureFields(
    vitals: VitalsInput,
    onChange: ((VitalsInput) -> VitalsInput) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    Column(modifier = modifier) {
        VitalsLabel(text = BLOOD_PRESSURE_LABEL)
        Spacer(modifier = Modifier.height(spacing.md))
        PairedFields(
            // 가장 긴 값인 세 자리 숫자와 단위가 함께 들어가야 함
            widestTexts = listOf("${VisitMemoLimits.SYSTOLIC_MAX}$BLOOD_PRESSURE_UNIT"),
            extraWidth = spacing.lg * 2 + spacing.sm * 2 + ClearButtonWidth,
            first = { fieldModifier ->
                VitalsField(
                    value = vitals.systolicText,
                    onValueChange = { text -> onChange { it.withSystolic(text) } },
                    placeholder = SYSTOLIC_PLACEHOLDER,
                    unit = BLOOD_PRESSURE_UNIT,
                    modifier = fieldModifier,
                )
            },
            second = { fieldModifier ->
                VitalsField(
                    value = vitals.diastolicText,
                    onValueChange = { text -> onChange { it.withDiastolic(text) } },
                    placeholder = DIASTOLIC_PLACEHOLDER,
                    unit = BLOOD_PRESSURE_UNIT,
                    modifier = fieldModifier,
                )
            },
        )
    }
}

/** 혈당 칸, 공복 / 식후 칩과 혈당 수치 (03-05 미리 적는 상태와 03-09 진료 요약 공통) */
@Composable
internal fun BloodSugarFields(
    vitals: VitalsInput,
    onChange: ((VitalsInput) -> VitalsInput) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    Column(modifier = modifier) {
        VitalsLabel(text = BLOOD_SUGAR_LABEL)
        // High fi 이름표와 칩 사이 6을 디자인 시스템 sm으로 맞춤
        Spacer(modifier = Modifier.height(spacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            BloodSugarTiming.entries.forEach { timing ->
                ItdamChip(
                    text = timing.label(),
                    selected = vitals.bloodSugarTiming == timing,
                    onClick = { onChange { it.withToggledTiming(timing) } },
                )
            }
        }
        Spacer(modifier = Modifier.height(spacing.md))
        VitalsField(
            value = vitals.bloodSugarText,
            onValueChange = { text -> onChange { it.withBloodSugar(text) } },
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

/** 화면 아래 [저장하기], 수치 칸 때문에 저장할 수 없으면 버튼 위에 이유 한 줄 */
@Composable
internal fun VitalsSaveBar(
    problem: VitalsInputProblem?,
    enabled: Boolean,
    onSave: () -> Unit,
) {
    Column {
        if (problem != null) {
            Text(
                text = problem.text(),
                style = ItdamTheme.typography.medium12,
                color = ItdamTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        // 스크롤되는 내용의 글자와 붙어 보이지 않도록 위를 띄움
                        .padding(top = ItdamTheme.spacing.sm)
                        .padding(horizontal = ItdamTheme.spacing.xl),
            )
        }
        ItdamBottomButton(text = SAVE, onClick = onSave, enabled = enabled)
    }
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

        VitalsInputProblem.BLOOD_PRESSURE_CLEARED -> {
            BLOOD_PRESSURE_CLEARED_TEXT
        }

        VitalsInputProblem.BLOOD_SUGAR_OUT_OF_RANGE -> {
            "$BLOOD_SUGAR_RANGE_PREFIX${VisitMemoLimits.BLOOD_SUGAR_MIN}$RANGE_DASH${VisitMemoLimits.BLOOD_SUGAR_MAX}$RANGE_SUFFIX"
        }
    }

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

// 임시 - 수치 안내 문구 정해지면 교체
private const val BLOOD_PRESSURE_INCOMPLETE_TEXT = "수축기와 이완기를 모두 적어 주세요"
private const val BLOOD_PRESSURE_CLEARED_TEXT = "저장한 혈압은 지울 수 없어요. 값을 적어 주세요"
private const val SYSTOLIC_RANGE_PREFIX = "수축기는 "
private const val DIASTOLIC_RANGE_PREFIX = "이완기는 "
private const val BLOOD_SUGAR_RANGE_PREFIX = "혈당은 "
private const val RANGE_DASH = "~"
private const val RANGE_JOIN = ", "
private const val RANGE_SUFFIX = " 사이로 적어 주세요"

/** 값이 있을 때 보이는 지우기 버튼의 폭, 공용 입력 칸의 지우기 칸과 같음 */
private val ClearButtonWidth = 24.dp

@ComponentPreviews
@Composable
private fun VitalsFieldsPreview() {
    ComponentPreviewSurface {
        BloodPressureFields(vitals = VitalsInput(systolicText = "128"), onChange = {})
        BloodSugarFields(vitals = VitalsInput(bloodSugarText = "110", bloodSugarTiming = BloodSugarTiming.FASTING), onChange = {})
        VitalsSaveBar(problem = VitalsInputProblem.BLOOD_PRESSURE_INCOMPLETE, enabled = false, onSave = {})
        VitalsSaveBar(problem = VitalsInputProblem.BLOOD_PRESSURE_CLEARED, enabled = false, onSave = {})
    }
}
