package com.itdam.app.feature.visit

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogContent

/** 03-02 수정 · 03-05 · 03-09에서 이미 삭제된 진료를 열거나 저장했을 때의 안내 팝업, 바깥을 누르거나 뒤로 가도 [확인]과 같음 */
@Composable
internal fun MissingVisitDialog(onConfirm: () -> Unit) {
    ItdamDialog(onDismiss = onConfirm, title = MISSING_VISIT) {
        ConfirmButton(onClick = onConfirm)
    }
}

@Composable
private fun ConfirmButton(onClick: () -> Unit) {
    ItdamButton(text = CONFIRM, onClick = onClick, modifier = Modifier.fillMaxWidth())
}

private const val CONFIRM = "확인"

// 임시 - 문구 확정되면 교체
private const val MISSING_VISIT = "이미 삭제된 진료예요"

@ComponentPreviews
@Composable
private fun MissingVisitDialogPreview() {
    ComponentPreviewSurface {
        ItdamDialogContent(title = MISSING_VISIT, message = null) {
            ConfirmButton(onClick = {})
        }
    }
}
