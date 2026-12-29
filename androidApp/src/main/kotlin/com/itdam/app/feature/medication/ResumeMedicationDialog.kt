package com.itdam.app.feature.medication

import androidx.compose.runtime.Composable
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogButtons
import com.itdam.app.designsystem.component.ItdamDialogContent

/**
 * 04-04 · 01-12를 열 때 저장하지 않고 남은 새 약 등록이 있으면 이어서 할지 물음
 * 바깥을 누르거나 뒤로 가면 [onDismiss]로 닫기만 하고 적던 내용은 그대로 둠
 */
@Composable
internal fun ResumeMedicationDialog(
    onStartNew: () -> Unit,
    onResume: () -> Unit,
    onDismiss: () -> Unit,
) {
    ItdamDialog(onDismiss = onDismiss, title = TITLE) {
        ItdamDialogButtons(dismissText = START_NEW, onDismiss = onStartNew, confirmText = RESUME, onConfirm = onResume)
    }
}

private const val TITLE = "등록하던 약이 있어요"
private const val START_NEW = "새로 등록"
private const val RESUME = "이어서 등록"

@ComponentPreviews
@Composable
private fun ResumeMedicationDialogPreview() {
    ComponentPreviewSurface {
        ItdamDialogContent(title = TITLE, message = null) {
            ItdamDialogButtons(dismissText = START_NEW, onDismiss = {}, confirmText = RESUME, onConfirm = {})
        }
    }
}
