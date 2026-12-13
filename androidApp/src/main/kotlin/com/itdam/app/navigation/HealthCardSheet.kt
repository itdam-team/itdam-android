// 임시 - 건강 카드 UI 이슈에서 High fi 초안 보고 모양 교체
package com.itdam.app.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlinx.coroutines.launch

/**
 * 02-01 홈 위에 펼쳐지는 05-01 건강 카드 시트
 * [건강카드 닫기] · 아래로 밀기 · 어두운 바깥 · 휴대폰의 뒤로 가기로 닫고, 완전히 접힌 뒤 [onCollapsed] 호출
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HealthCardSheet(
    onCollapsed: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onCollapsed, sheetState = sheetState, modifier = modifier) {
        HealthCardSheetContent(
            onClose = {
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    if (!sheetState.isVisible) onCollapsed()
                }
            },
            content = content,
        )
    }
}

/** 시트 안의 내용, 위에 [건강카드 닫기]를 두고 그 아래를 [content]로 채움 */
@Composable
private fun HealthCardSheetContent(
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    // 화면정의서 05-01: 화면 높이의 약 3분의 2까지 올라옴, 넘치는 내용은 content 안에서 스크롤
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(SHEET_HEIGHT_FRACTION),
    ) {
        TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text(CLOSE_TEXT)
        }
        content()
    }
}

private const val CLOSE_TEXT = "건강카드 닫기"
private const val SHEET_HEIGHT_FRACTION = 2f / 3f

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_CONTENT_TEXT = "건강 카드 내용"

@Preview
@Composable
private fun HealthCardSheetContentPreview() {
    ItdamTheme {
        Surface {
            HealthCardSheetContent(onClose = {}) { Text(PREVIEW_CONTENT_TEXT) }
        }
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun HealthCardSheetContentLargeFontPreview() {
    ItdamTheme {
        Surface {
            HealthCardSheetContent(onClose = {}) { Text(PREVIEW_CONTENT_TEXT) }
        }
    }
}
