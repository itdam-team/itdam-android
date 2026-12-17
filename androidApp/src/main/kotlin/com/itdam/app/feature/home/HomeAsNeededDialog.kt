package com.itdam.app.feature.home

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogContent
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.rule.AsNeededAnswer
import com.itdam.app.domain.rule.AsNeededConfirmation

/**
 * 02-03 필요할 때 먹는 약 확인 팝업, 묶음 이름과 그 묶음의 필요할 때 먹는 약 · 한 번에 먹는 양 표시
 * 바깥을 누르거나 뒤로 가기를 하면 [안 먹었어요]와 같이 매일 먹는 약만 체크 (2026-12-17 사용자 결정)
 * 임시 - 02-03 High fi 나오면 모양 교체, 지금은 공용 팝업 틀 (2026-12-17 사용자 결정)
 */
@Composable
internal fun AsNeededConfirmDialog(
    confirmation: AsNeededConfirmation,
    onAnswer: (AsNeededAnswer) -> Unit,
) {
    ItdamDialog(
        onDismiss = { onAnswer(AsNeededAnswer.NOT_TAKEN) },
        title = TITLE,
        message = confirmation.message(),
    ) {
        AnswerButtons(onAnswer = onAnswer)
    }
}

@Composable
private fun RowScope.AnswerButtons(onAnswer: (AsNeededAnswer) -> Unit) {
    ItdamButton(
        text = NOT_TAKEN_TEXT,
        onClick = { onAnswer(AsNeededAnswer.NOT_TAKEN) },
        type = ItdamButtonType.Secondary,
        modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
    )
    ItdamButton(
        text = TAKEN_TEXT,
        onClick = { onAnswer(AsNeededAnswer.TAKEN) },
        modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
    )
}

// 묶음 이름 아래에 「· 예시해열정 1정」처럼 약마다 한 줄
private fun AsNeededConfirmation.message(): String =
    (listOf(bundleName) + asNeededMedications.map { "$BULLET${it.name} ${it.dose}" }).joinToString(LINE_BREAK)

private const val TITLE = "필요할 때 먹는 약도 드셨나요?"
private const val NOT_TAKEN_TEXT = "안 먹었어요"
private const val TAKEN_TEXT = "먹었어요"
private const val BULLET = "· "
private const val LINE_BREAK = "\n"

private val PreviewConfirmation =
    AsNeededConfirmation(
        timeSlot = MedicationTimeSlot.MORNING,
        bundleId = "bp",
        bundleName = "고혈압약",
        dailyKeys = emptyList(),
        asNeededMedications =
            listOf(
                ScheduledMedication(
                    id = "fever",
                    name = "예시해열정",
                    dose = "1정",
                    timing = MedicationTiming.AFTER_MEAL,
                    isAsNeeded = true,
                    isChecked = false,
                ),
            ),
    )

@ComponentPreviews
@Composable
private fun AsNeededConfirmDialogPreview() {
    ComponentPreviewSurface {
        ItdamDialogContent(title = TITLE, message = PreviewConfirmation.message()) {
            AnswerButtons(onAnswer = {})
        }
    }
}
