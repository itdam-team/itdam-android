// 임시 - 화면 초안(#7~#12) 나오면 화면마다 교체
package com.itdam.app.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 임시 화면의 버튼 하나, [sheet]가 있으면 그 시트 · 팝업을 열고 없으면 [onClick] 호출
 * [case]는 들어온 경로나 상태에 따라 갈 곳이 달라질 때 어느 경우인지 표시
 */
internal data class PlaceholderAction(
    val text: String,
    val target: ScreenInfo? = null,
    val case: String? = null,
    val sheet: PlaceholderSheet? = null,
    val onClick: () -> Unit = {},
)

/** 연 화면 위에 띄우는 임시 시트 · 팝업, 라우트가 아닌 연 화면의 상태 */
internal data class PlaceholderSheet(
    val info: ScreenInfo,
    val actions: List<PlaceholderAction> = emptyList(),
    val isDialog: Boolean = false,
)

/**
 * 화면 초안 전까지 쓰는 공용 임시 화면, 화면 번호 · 이름과 화면정의서에 적힌 이동 버튼만 표시
 * 시트 · 팝업을 여는 버튼을 누르면 이 화면 위에 임시 시트 · 팝업 표시
 * [contentOverlay]는 본문 위 · [bottomBar] 아래에 겹쳐 그림
 */
@Composable
internal fun PlaceholderScreen(
    info: ScreenInfo,
    actions: List<PlaceholderAction>,
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
    contentOverlay: @Composable () -> Unit = {},
) {
    var openedSheet by remember { mutableStateOf<PlaceholderSheet?>(null) }
    // 시트 안의 버튼도 같은 처리, 다른 시트를 여는 버튼이면 시트를 바꾸고 아니면 시트를 닫고 이동
    val runAction: (PlaceholderAction) -> Unit = { action ->
        openedSheet = action.sheet
        if (action.sheet == null) action.onClick()
    }

    Scaffold(
        modifier = modifier,
        bottomBar = bottomBar,
    ) { innerPadding ->
        Box {
            PlaceholderBody(
                info = info,
                actions = actions,
                onAction = runAction,
                modifier =
                    Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                footer = { DebugSignupStageButton() },
            )
            contentOverlay()
        }
    }

    openedSheet?.let { sheet ->
        PlaceholderSheetHost(
            sheet = sheet,
            onAction = runAction,
            onDismiss = { openedSheet = null },
        )
    }
}

/** 임시 시트 · 팝업 하나를 띄움, 02-01 홈의 건강 카드 시트 위 팝업에도 사용 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaceholderSheetHost(
    sheet: PlaceholderSheet,
    onAction: (PlaceholderAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val closeButton: @Composable ColumnScope.() -> Unit = {
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text(CLOSE_TEXT)
        }
    }
    if (sheet.isDialog) {
        Dialog(onDismissRequest = onDismiss) {
            Surface(shape = MaterialTheme.shapes.large) {
                PlaceholderBody(sheet.info, sheet.actions, onAction, footer = closeButton)
            }
        }
    } else {
        ModalBottomSheet(onDismissRequest = onDismiss) {
            PlaceholderBody(sheet.info, sheet.actions, onAction, footer = closeButton)
        }
    }
}

/** 화면 번호 · 이름과 이동 버튼 목록, 02-01 홈의 건강 카드 시트 내용에도 사용 */
@Composable
internal fun PlaceholderBody(
    info: ScreenInfo,
    actions: List<PlaceholderAction>,
    onAction: (PlaceholderAction) -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(PlaceholderPadding),
        verticalArrangement = Arrangement.spacedBy(ItemSpacing),
    ) {
        PlaceholderTitle(info)
        actions.forEach { action ->
            PlaceholderActionButton(action, onClick = { onAction(action) }, modifier = Modifier.fillMaxWidth())
        }
        footer()
    }
}

/** 임시 화면의 화면 번호와 이름, 02-02 추가 메뉴에도 사용 */
@Composable
internal fun PlaceholderTitle(
    info: ScreenInfo,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        Text(text = info.number, style = MaterialTheme.typography.labelLarge)
        Text(text = info.title, style = MaterialTheme.typography.titleLarge)
    }
}

/** 임시 화면의 버튼 하나, 버튼 글자와 갈 화면 번호 · 이름 표시 */
@Composable
internal fun PlaceholderActionButton(
    action: PlaceholderAction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(onClick = onClick, modifier = modifier) {
        PlaceholderActionLabel(action)
    }
}

@Composable
private fun PlaceholderActionLabel(action: PlaceholderAction) {
    Column(modifier = Modifier.fillMaxWidth()) {
        action.case?.let { case ->
            Text(
                text = case,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val target = action.sheet?.info ?: action.target
        val label =
            if (target == null) {
                action.text
            } else {
                action.text + ARROW_SEPARATOR + target.number + NUMBER_TITLE_SEPARATOR + target.title
            }
        Text(text = label, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

private const val CLOSE_TEXT = "닫기"
private const val ARROW_SEPARATOR = " → "
private const val NUMBER_TITLE_SEPARATOR = " "

/** 임시 화면 본문의 안쪽 여백, 02-02 추가 메뉴의 번호 · 이름에도 사용 */
internal val PlaceholderPadding = 24.dp
private val ItemSpacing = 8.dp

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_ACTION_TEXT = "전체 일정 보기"
private const val PREVIEW_CASE_TEXT = "필요할 때 먹는 약이 들어 있을 때"
private const val PREVIEW_SHEET_ACTION_TEXT = "시간대별 체크"

private val previewActions =
    listOf(
        PlaceholderAction(text = PREVIEW_ACTION_TEXT, target = ScreenInfo.VISIT_LIST),
        PlaceholderAction(
            text = PREVIEW_SHEET_ACTION_TEXT,
            case = PREVIEW_CASE_TEXT,
            sheet = PlaceholderSheet(ScreenInfo.AS_NEEDED_MEDICATION_DIALOG, isDialog = true),
        ),
    )

@Preview
@Composable
private fun PlaceholderScreenPreview() {
    ItdamTheme {
        PlaceholderScreen(info = ScreenInfo.HOME, actions = previewActions)
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun PlaceholderScreenLargeFontPreview() {
    ItdamTheme {
        PlaceholderScreen(info = ScreenInfo.HOME, actions = previewActions)
    }
}
