package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 불러오는 중에 내용 자리에 두는 회색 자리 표시, 크기는 [modifier]로 내용 자리에 맞춤
 * 움직임 없는 bg/surface-subtle 상자 (피그마에 값 없음, 2026-12-13 사용자 결정)
 */
@Composable
internal fun ItdamLoadingPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier.background(
                ItdamTheme.colors.bgSurfaceSubtle,
                RoundedCornerShape(ItdamTheme.radius.xs),
            ),
    )
}

private val PreviewTitleHeight = 24.dp
private val PreviewCardHeight = 120.dp
private val PreviewRowHeight = 64.dp

@ComponentPreviews
@Composable
private fun ItdamLoadingPlaceholderPreview() {
    ComponentPreviewSurface {
        ItdamLoadingPlaceholder(modifier = Modifier.fillMaxWidth().height(PreviewTitleHeight))
        ItdamLoadingPlaceholder(modifier = Modifier.fillMaxWidth().height(PreviewCardHeight))
        ItdamLoadingPlaceholder(modifier = Modifier.fillMaxWidth().height(PreviewRowHeight))
    }
}
