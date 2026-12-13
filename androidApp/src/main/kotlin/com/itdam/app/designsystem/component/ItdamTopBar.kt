package com.itdam.app.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamTheme

private const val BACK_TEXT = "뒤로"
private const val TRANSPARENT_ALPHA = 0f

private val BackIconSize = 18.dp

/**
 * 화면 위 머리글, 왼쪽 [뒤로] 버튼과 가운데 제목 표시
 * [onBack]이 없으면 [뒤로] 버튼 없이 제목만 표시
 */
@Composable
internal fun ItdamTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    windowInsets: WindowInsets = WindowInsets.statusBars,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                .heightIn(min = MinTouchSize)
                .padding(horizontal = ItdamTheme.spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            BackButton(onClick = onBack)
        }
        Text(
            text = title,
            style = ItdamTheme.typography.semiBold16,
            color = ItdamTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        // 제목을 화면 가운데에 두면서 [뒤로]와 겹치지 않도록 오른쪽에 같은 폭의 빈 자리를 둠
        if (onBack != null) {
            BackButton(
                onClick = {},
                enabled = false,
                modifier =
                    Modifier
                        .alpha(TRANSPARENT_ALPHA)
                        .clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier =
            modifier
                .heightIn(min = MinTouchSize)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xxs),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = null,
            tint = ItdamTheme.colors.iconDefault,
            modifier = Modifier.size(BackIconSize),
        )
        Text(text = BACK_TEXT, style = ItdamTheme.typography.regular16, color = ItdamTheme.colors.textPrimary)
    }
}

private const val PREVIEW_TITLE = "기본 정보"
private const val PREVIEW_LONG_TITLE = "약봉투 내용이 맞나요? 아주 긴 제목"

// Preview에는 상태 표시줄이 없어 위쪽 여백을 비움
private val PreviewInsets = WindowInsets(0)

@ComponentPreviews
@Composable
private fun ItdamTopBarPreview() {
    ComponentPreviewSurface {
        ItdamTopBar(title = PREVIEW_TITLE, onBack = {}, windowInsets = PreviewInsets)
        ItdamTopBar(title = PREVIEW_TITLE, windowInsets = PreviewInsets)
        ItdamTopBar(title = PREVIEW_LONG_TITLE, onBack = {}, windowInsets = PreviewInsets)
    }
}
