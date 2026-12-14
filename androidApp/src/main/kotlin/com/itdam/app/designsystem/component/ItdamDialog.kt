package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 화면 가운데에 뜨는 팝업 틀, 글자 줄과 아래 버튼 줄 표시
 * 바깥을 누르거나 뒤로 가기를 하면 [onDismiss]를 불러 닫고 아래 화면은 그대로 둠
 * [buttons]에는 [ItdamButton]을 `Modifier.weight(FILL_REMAINING_WEIGHT)`로 나란히 둠
 */
@Composable
internal fun ItdamDialog(
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    buttons: @Composable RowScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        // 창 뒤 어두운 배경을 시트와 같은 정도로 맞춤
        val view = LocalView.current
        SideEffect { (view.parent as? DialogWindowProvider)?.window?.setDimAmount(SCRIM_ALPHA) }
        ItdamDialogContent(title = title, message = message, modifier = modifier, buttons = buttons)
    }
}

/**
 * 팝업 창 없이 그리는 팝업 안쪽 내용, [ItdamDialog]가 쓰고 팝업을 쓰는 부품의 Preview에서도 사용
 * 모서리는 와이어프레임 그대로 각지게 둠
 */
@Composable
internal fun ItdamDialogContent(
    title: String,
    message: String?,
    modifier: Modifier = Modifier,
    buttons: @Composable RowScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(ItdamTheme.colors.bgSurface, RectangleShape)
                .border(BorderWidth, ItdamTheme.colors.borderStrong, RectangleShape)
                .padding(
                    start = ItdamTheme.spacing.lg,
                    top = ItdamTheme.spacing.xl,
                    end = ItdamTheme.spacing.lg,
                    bottom = ItdamTheme.spacing.lg,
                ),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        DialogText(text = title)
        message?.let { DialogText(text = it) }
        Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl), content = buttons)
    }
}

@Composable
private fun DialogText(text: String) {
    Text(
        text = text,
        style = ItdamTheme.typography.semiBold16,
        color = ItdamTheme.colors.textPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

private const val PREVIEW_TITLE = "예시내과 · 오후 2시"
private const val PREVIEW_MESSAGE = "이 진료가 맞나요?"
private const val PREVIEW_DISMISS = "이 진료가 아니에요"
private const val PREVIEW_CONFIRM = "맞아요"

@ComponentPreviews
@Composable
private fun ItdamDialogPreview() {
    ComponentPreviewSurface {
        ItdamDialogContent(title = PREVIEW_TITLE, message = PREVIEW_MESSAGE) {
            ItdamButton(
                text = PREVIEW_DISMISS,
                onClick = {},
                type = ItdamButtonType.Secondary,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            ItdamButton(text = PREVIEW_CONFIRM, onClick = {}, modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        }
    }
}
