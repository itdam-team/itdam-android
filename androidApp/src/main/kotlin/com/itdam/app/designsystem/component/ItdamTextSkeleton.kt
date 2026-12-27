package com.itdam.app.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import com.itdam.app.designsystem.theme.ItdamTheme

/** 글을 불러오는 동안 두는 글 줄 모양의 자리 표시, 줄 높이는 [style]의 글자 크기를 따르고 마지막 줄은 짧게 둠 */
@Composable
internal fun ItdamTextSkeleton(
    lineCount: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = ItdamTheme.typography.regular16,
) {
    val lineHeight = with(LocalDensity.current) { style.fontSize.toDp() }
    Column(modifier = modifier.fillMaxWidth().shimmer(), verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        repeat(lineCount) { index ->
            val widthFraction = if (index == lineCount - 1) LAST_LINE_WIDTH_FRACTION else FULL_WIDTH_FRACTION
            ItdamLoadingPlaceholder(modifier = Modifier.fillMaxWidth(widthFraction).height(lineHeight))
        }
    }
}

private const val FULL_WIDTH_FRACTION = 1f
private const val LAST_LINE_WIDTH_FRACTION = 0.6f
private const val PREVIEW_LINE_COUNT = 5

@ComponentPreviews
@Composable
private fun ItdamTextSkeletonPreview() {
    ComponentPreviewSurface {
        ItdamTextSkeleton(lineCount = PREVIEW_LINE_COUNT)
    }
}
