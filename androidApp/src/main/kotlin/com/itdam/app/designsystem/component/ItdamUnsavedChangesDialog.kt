package com.itdam.app.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private const val UNSAVED_CHANGES_TITLE = "저장하지 않고 나갈까요?"

// 버튼 문구는 화면정의서에 없어 01-06 삭제 확인 팝업([취소] [삭제])과 같은 형식으로 둠 (2026-12-13 사용자 결정)
private const val CANCEL_TEXT = "취소"
private const val LEAVE_TEXT = "나가기"

/**
 * 저장하지 않은 입력이 있을 때 뒤로 가면 띄우는 확인 팝업
 * [취소]나 바깥을 누르면 [onDismiss]로 팝업만 닫고 입력을 유지, [나가기]를 누르면 [onLeave]로 저장하지 않고 나감
 */
@Composable
internal fun ItdamUnsavedChangesDialog(
    onDismiss: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ItdamDialog(onDismiss = onDismiss, title = UNSAVED_CHANGES_TITLE, modifier = modifier) {
        UnsavedChangesButtons(onCancel = onDismiss, onLeave = onLeave)
    }
}

@Composable
private fun RowScope.UnsavedChangesButtons(
    onCancel: () -> Unit,
    onLeave: () -> Unit,
) {
    ItdamButton(
        text = CANCEL_TEXT,
        onClick = onCancel,
        type = ItdamButtonType.Secondary,
        modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
    )
    ItdamButton(text = LEAVE_TEXT, onClick = onLeave, modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
}

@ComponentPreviews
@Composable
private fun ItdamUnsavedChangesDialogPreview() {
    ComponentPreviewSurface {
        ItdamDialogContent(title = UNSAVED_CHANGES_TITLE, message = null) {
            UnsavedChangesButtons(onCancel = {}, onLeave = {})
        }
    }
}
