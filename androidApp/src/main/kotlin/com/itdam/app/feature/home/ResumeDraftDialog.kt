package com.itdam.app.feature.home

import androidx.compose.runtime.Composable
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogButtons
import com.itdam.app.designsystem.component.ItdamDialogContent

/**
 * 02-01에서 앱을 새로 켰을 때 저장하지 않고 남은 내용이 있으면 이어서 쓸지 물음
 * 병원이나 약 이름이 드러나지 않도록 종류와 상관없이 같은 문구, 바깥을 누르거나 뒤로 가면 [나중에]와 같음
 */
@Composable
internal fun ResumeDraftDialog(
    onLater: () -> Unit,
    onResume: () -> Unit,
) {
    ItdamDialog(onDismiss = onLater, title = TITLE) {
        ItdamDialogButtons(dismissText = LATER, onDismiss = onLater, confirmText = RESUME, onConfirm = onResume)
    }
}

private const val TITLE = "작성하던 내용이 있어요"
private const val LATER = "나중에"
private const val RESUME = "이어서 쓰기"

@ComponentPreviews
@Composable
private fun ResumeDraftDialogPreview() {
    ComponentPreviewSurface {
        ItdamDialogContent(title = TITLE, message = null) {
            ItdamDialogButtons(dismissText = LATER, onDismiss = {}, confirmText = RESUME, onConfirm = {})
        }
    }
}
