package com.itdam.app.designsystem.component

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 화면 아래에 꽉 차게 두는 버튼, 버튼을 좌우 여백과 시스템 내비게이션 바 위에 배치
 * 기본은 Primary, 그림에서 흰 바탕 버튼은 [type]을 Secondary로 둠 (2026-12-14 사용자 결정)
 * 불러오는 중 · 저장 중에는 [enabled]를 꺼서 비활성으로 표시
 */
@Composable
internal fun ItdamBottomButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: ItdamButtonType = ItdamButtonType.Primary,
    enabled: Boolean = true,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    ItdamButton(
        text = text,
        onClick = onClick,
        type = type,
        enabled = enabled,
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                // 와이어프레임의 아래 여백은 아이폰 홈 막대 자리라 lg로 둠 (피그마에 값 없음, 2026-12-13 사용자 결정)
                .padding(start = ItdamTheme.spacing.xl, end = ItdamTheme.spacing.xl, bottom = ItdamTheme.spacing.lg),
    )
}

private const val PREVIEW_TEXT = "다음"

@ComponentPreviews
@Composable
private fun ItdamBottomButtonPreview() {
    ComponentPreviewSurface {
        ItdamBottomButton(text = PREVIEW_TEXT, onClick = {}, windowInsets = PreviewWindowInsets)
        ItdamBottomButton(text = PREVIEW_TEXT, onClick = {}, enabled = false, windowInsets = PreviewWindowInsets)
        ItdamBottomButton(
            text = PREVIEW_TEXT,
            onClick = {},
            type = ItdamButtonType.Secondary,
            windowInsets = PreviewWindowInsets,
        )
    }
}
