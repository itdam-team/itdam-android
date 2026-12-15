package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 화면 아래에 작은 [건너뛰기]와 넓은 [다음으로]를 나란히 두는 버튼 줄 (High fi 문진 화면 기준)
 * [건너뛰기]는 옅은 회색 바탕에 회색 글자, [다음으로]는 Primary 버튼으로 남은 폭을 모두 차지
 * 불러오는 중 · 저장 중에는 [skipEnabled]로 [건너뛰기]를 끄고, 꺼지면 회색 바탕에 흐린 글자로 표시 (High fi에 그림 없음, 2026-12-16 사용자 결정)
 * [다음으로]를 누를 수 없는 이유 한 줄은 쓰는 화면이 버튼 줄 위에 둠
 * 위치와 여백은 [ItdamBottomButton]과 같고, 두 버튼 높이는 High fi 51 대신 단독 버튼과 같은 높이 (2026-12-15 사용자 결정)
 */
@Composable
internal fun ItdamBottomButtonRow(
    skipText: String,
    onSkip: () -> Unit,
    nextText: String,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    nextEnabled: Boolean = true,
    skipEnabled: Boolean = true,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                .padding(start = ItdamTheme.spacing.xl, end = ItdamTheme.spacing.xl, bottom = ItdamTheme.spacing.lg)
                // 글자가 커져 한쪽 버튼이 두 줄이 되어도 두 버튼 높이를 맞춤
                .height(IntrinsicSize.Min),
        // High fi 두 버튼 사이 13을 md로 맞춤 (2026-12-15 사용자 결정)
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        SkipButton(text = skipText, onClick = onSkip, enabled = skipEnabled, modifier = Modifier.fillMaxHeight())
        ItdamButton(
            text = nextText,
            onClick = onNext,
            enabled = nextEnabled,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT).fillMaxHeight(),
        )
    }
}

/** 버튼 줄 왼쪽의 작은 [건너뛰기] 버튼, 옅은 회색 바탕에 회색 글자, 꺼지면 흐린 글자 */
@Composable
private fun SkipButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Box(
        modifier =
            modifier
                .heightIn(min = MinTouchSize)
                .clip(shape)
                .background(ItdamTheme.colors.bgCanvas, shape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                // 높이를 Large 버튼과 같게 하려고 같은 안쪽 여백 lg를 씀
                .padding(ItdamTheme.spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ItdamTheme.typography.semiBold16,
            color = if (enabled) ItdamTheme.colors.textTertiary else ItdamTheme.colors.textDisabled,
        )
    }
}

private const val PREVIEW_SKIP = "건너뛰기"
private const val PREVIEW_NEXT = "다음으로"

@ComponentPreviews
@Composable
private fun ItdamBottomButtonRowPreview() {
    ComponentPreviewSurface {
        ItdamBottomButtonRow(
            skipText = PREVIEW_SKIP,
            onSkip = {},
            nextText = PREVIEW_NEXT,
            onNext = {},
            windowInsets = PreviewWindowInsets,
        )
        ItdamBottomButtonRow(
            skipText = PREVIEW_SKIP,
            onSkip = {},
            nextText = PREVIEW_NEXT,
            onNext = {},
            nextEnabled = false,
            skipEnabled = false,
            windowInsets = PreviewWindowInsets,
        )
    }
}
