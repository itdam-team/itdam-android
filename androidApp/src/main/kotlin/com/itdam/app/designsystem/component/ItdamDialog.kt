package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 화면 가운데에 뜨는 팝업, 가운데 정렬한 제목 · 안내와 아래 버튼 표시
 * 바깥을 누르거나 뒤로 가기를 하면 [onDismiss]를 불러 닫고 아래 화면은 그대로 둠
 * [buttons]에는 [ItdamDialogButtons]를 둠
 */
@Composable
internal fun ItdamDialog(
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    buttons: @Composable () -> Unit,
) {
    ItdamDialogWindow(onDismiss = onDismiss) {
        ItdamDialogContent(title = title, message = message, modifier = modifier, buttons = buttons)
    }
}

/** 팝업 창, 화면 좌우를 xl씩 비우고 뒤를 시트와 같은 정도로 어둡게 함, 안쪽에는 [ItdamDialogBox]를 둠 */
@Composable
internal fun ItdamDialogWindow(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val view = LocalView.current
        SideEffect { (view.parent as? DialogWindowProvider)?.window?.setDimAmount(SCRIM_ALPHA) }
        Column(modifier = Modifier.narrowBy(ItdamTheme.spacing.xl)) { content() }
    }
}

/** 팝업 창 없이 그리는 제목 · 안내 팝업의 안쪽, [ItdamDialog]와 팝업을 쓰는 컴포넌트의 Preview에서 사용 */
@Composable
internal fun ItdamDialogContent(
    title: String,
    message: String?,
    modifier: Modifier = Modifier,
    buttons: @Composable () -> Unit,
) {
    ItdamDialogBox(modifier = modifier, buttons = buttons) {
        // High fi 제목과 안내 사이 3을 디자인 시스템 xs로 맞춤
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
            Text(
                text = title,
                style = ItdamTheme.typography.semiBold16,
                color = ItdamTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (message != null) {
                Text(
                    text = message,
                    style = ItdamTheme.typography.medium14,
                    color = ItdamTheme.colors.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * 팝업의 둥근 흰 상자, 내용이 화면보다 길면 [content]만 스크롤하고 [buttons]는 항상 보임
 * High fi 모서리 28은 디자인 시스템 xxl로 맞춤
 */
@Composable
internal fun ItdamDialogBox(
    modifier: Modifier = Modifier,
    buttons: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(ItdamTheme.colors.bgSurface, RoundedCornerShape(ItdamTheme.radius.xxl))
                .padding(ItdamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        Column(
            modifier =
                Modifier
                    .weight(weight = FILL_REMAINING_WEIGHT, fill = false)
                    .verticalScroll(rememberScrollState()),
            content = content,
        )
        buttons()
    }
}

/** 왼쪽에 맞춘 [question]과 그 아래 회색 상자, 상자에는 물어보는 대상의 이름 [subject]와 설명 [details]를 줄마다 표시, [ItdamDialogBox] 안에 씀 */
@Composable
internal fun ItdamDialogQuestion(
    question: String,
    subject: String,
    details: List<String>,
) {
    val colors = ItdamTheme.colors
    val spacing = ItdamTheme.spacing
    Text(text = question, style = ItdamTheme.typography.semiBold16, color = colors.textPrimary)
    // High fi 질문과 상자 사이 14를 디자인 시스템 lg로 맞춤
    Spacer(modifier = Modifier.height(spacing.lg))
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.bgCanvas, RoundedCornerShape(ItdamTheme.radius.md))
                // High fi 위아래 15를 디자인 시스템 lg로 맞춤
                .padding(spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(text = subject, style = ItdamTheme.typography.semiBold20, color = colors.textPrimary, textAlign = TextAlign.Center)
        details.forEach { detail ->
            Text(text = detail, style = ItdamTheme.typography.medium14, color = colors.textTertiary, textAlign = TextAlign.Center)
        }
    }
}

/** 팝업 아래 버튼 두 개, 왼쪽 검정 [dismissText] · 오른쪽 파랑 [confirmText]이고 한쪽 글자가 여러 줄이면 높이를 맞춤 */
@Composable
internal fun ItdamDialogButtons(
    dismissText: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        ItdamButton(
            text = dismissText,
            onClick = onDismiss,
            type = ItdamButtonType.Inverse,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT).fillMaxHeight(),
        )
        ItdamButton(
            text = confirmText,
            onClick = onConfirm,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT).fillMaxHeight(),
        )
    }
}

// 여백을 안쪽에 두면 창이 화면 끝까지 넓어져 상자 옆을 눌러도 닫히지 않으므로 창 폭 자체를 줄임
private fun Modifier.narrowBy(side: Dp): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.offset(horizontal = -side.roundToPx() * 2))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

private const val PREVIEW_TITLE = "진료를 종료하시겠어요?"
private const val PREVIEW_MESSAGE = "지금까지 입력한 내용이 저장됩니다"
private const val PREVIEW_DISMISS = "아니요"
private const val PREVIEW_CONFIRM = "네"

@ComponentPreviews
@Composable
private fun ItdamDialogPreview() {
    ItdamTheme {
        Column(modifier = Modifier.background(ItdamTheme.colors.bgCanvas).padding(ItdamTheme.spacing.xl)) {
            ItdamDialogContent(title = PREVIEW_TITLE, message = PREVIEW_MESSAGE) {
                ItdamDialogButtons(dismissText = PREVIEW_DISMISS, onDismiss = {}, confirmText = PREVIEW_CONFIRM, onConfirm = {})
            }
        }
    }
}
