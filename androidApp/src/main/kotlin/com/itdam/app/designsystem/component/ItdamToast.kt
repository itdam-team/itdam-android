package com.itdam.app.designsystem.component

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itdam.app.designsystem.theme.ItdamTheme

private const val SAVE_FAILED_TEXT = "저장하지 못했어요"

/**
 * 화면 아래에 잠깐 떴다 사라지는 토스트 자리, Scaffold의 snackbarHost에 둠
 * 시트는 화면의 토스트를 가리므로 [ItdamBottomSheet]의 toastHostState로 넘겨 시트 내용 아래에 표시
 * 팝업은 화면의 토스트를 가리지 않고 팝업 안에 두면 버튼을 덮어 화면의 토스트를 그대로 씀 (에뮬레이터 확인)
 * 바탕 bg/inverse, 글자 regular14 흰색, 모서리 xs (피그마에 값 없음)
 */
@Composable
internal fun ItdamToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        ToastBody(message = data.visuals.message)
    }
}

/** [message]를 토스트로 표시, 떠 있던 토스트는 지우고 새로 띄워 여러 번 실패해도 줄지어 뜨지 않음 */
internal suspend fun SnackbarHostState.showToast(message: String) {
    currentSnackbarData?.dismiss()
    showSnackbar(message = message)
}

/** 저장 실패 토스트 표시, 화면이나 시트는 닫지 않고 입력한 내용을 그대로 둔 채 사용 */
internal suspend fun SnackbarHostState.showSaveFailedToast() {
    showToast(message = SAVE_FAILED_TEXT)
}

@Composable
private fun ToastBody(message: String) {
    Snackbar(
        shape = RoundedCornerShape(ItdamTheme.radius.xs),
        containerColor = ItdamTheme.colors.bgInverse,
        contentColor = ItdamTheme.colors.textOnColor,
    ) {
        Text(text = message, style = ItdamTheme.typography.regular14)
    }
}

@ComponentPreviews
@Composable
private fun ItdamToastPreview() {
    ComponentPreviewSurface {
        ToastBody(message = SAVE_FAILED_TEXT)
    }
}
