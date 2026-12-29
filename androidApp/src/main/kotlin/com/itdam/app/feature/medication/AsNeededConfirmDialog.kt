package com.itdam.app.feature.medication

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamDialogBox
import com.itdam.app.designsystem.component.ItdamDialogButtons
import com.itdam.app.designsystem.component.ItdamDialogQuestion
import com.itdam.app.designsystem.component.ItdamDialogWindow
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.rule.AsNeededAnswer
import com.itdam.app.domain.rule.AsNeededConfirmation
import kotlinx.coroutines.delay

/**
 * 02-03 필요할 때 먹는 약 확인 팝업, 묶음 이름과 그 묶음의 필요할 때 먹는 약 · 한 번에 먹는 양 표시
 * 바깥을 누르거나 뒤로 가기를 하면 [안 먹었어요]와 같이 매일 먹는 약만 체크
 * 묶음이 여러 개면 같은 자리에 다음 팝업이 바로 떠, 빠르게 두 번 누른 답이 보지 못한 묶음에 저장되지 않도록 뜬 직후의 누르기는 받지 않음
 */
@Composable
internal fun AsNeededConfirmDialog(
    confirmation: AsNeededConfirmation,
    onAnswer: (AsNeededAnswer) -> Unit,
) {
    var acceptsAnswer by remember(confirmation) { mutableStateOf(false) }
    LaunchedEffect(confirmation) {
        delay(IGNORE_TAP_MS)
        acceptsAnswer = true
    }
    val answer: (AsNeededAnswer) -> Unit = { if (acceptsAnswer) onAnswer(it) }

    ItdamDialogWindow(onDismiss = { answer(AsNeededAnswer.NOT_TAKEN) }) {
        AsNeededConfirmContent(confirmation = confirmation, onAnswer = answer)
    }
}

@Composable
private fun AsNeededConfirmContent(
    confirmation: AsNeededConfirmation,
    onAnswer: (AsNeededAnswer) -> Unit,
) {
    ItdamDialogBox(buttons = { AnswerButtons(onAnswer = onAnswer) }) {
        ItdamDialogQuestion(
            question = QUESTION,
            subject = confirmation.bundleName,
            // 「예시해열정 1정」처럼 약마다 한 줄
            details = confirmation.asNeededMedications.map { "${it.name} ${it.dose}" },
        )
    }
}

@Composable
private fun AnswerButtons(onAnswer: (AsNeededAnswer) -> Unit) {
    ItdamDialogButtons(
        dismissText = NOT_TAKEN_TEXT,
        onDismiss = { onAnswer(AsNeededAnswer.NOT_TAKEN) },
        confirmText = TAKEN_TEXT,
        onConfirm = { onAnswer(AsNeededAnswer.TAKEN) },
    )
}

private const val QUESTION = "필요할 때 먹는 약도 드셨나요?"
private const val NOT_TAKEN_TEXT = "안 먹었어요"
private const val TAKEN_TEXT = "먹었어요"

/** 팝업이 뜬 뒤 누르기를 받지 않는 시간, 빠르게 두 번 누르는 간격보다 길고 읽고 누르는 데는 걸리지 않는 값 */
private const val IGNORE_TAP_MS = 500L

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
                    isAsNeeded = true,
                    isChecked = false,
                ),
            ),
    )

@ComponentPreviews
@Composable
private fun AsNeededConfirmDialogPreview() {
    ComponentPreviewSurface {
        AsNeededConfirmContent(confirmation = PreviewConfirmation, onAnswer = {})
    }
}
