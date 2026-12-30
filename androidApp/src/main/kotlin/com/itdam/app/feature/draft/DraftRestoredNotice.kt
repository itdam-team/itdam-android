package com.itdam.app.feature.draft

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.theme.ItdamTheme

/** 03-05 · 03-09 · 04-05를 적던 내용으로 채워 열었을 때 제목 아래에 두는 한 줄, High fi에 그림이 없어 다른 안내 글과 같은 모양 */
@Composable
internal fun DraftRestoredNotice(modifier: Modifier = Modifier) {
    Text(
        text = DRAFT_RESTORED,
        style = ItdamTheme.typography.regular14,
        color = ItdamTheme.colors.textSecondary,
        modifier = modifier,
    )
}

private const val DRAFT_RESTORED = "작성하던 내용을 불러왔어요"

@ComponentPreviews
@Composable
private fun DraftRestoredNoticePreview() {
    ComponentPreviewSurface { DraftRestoredNotice() }
}
