package com.itdam.app.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
private const val CLOSE_TEXT = "닫기"
private const val TRANSPARENT_ALPHA = 0f

private val BarIconSize = 24.dp

/**
 * 화면 위 머리글, 왼쪽 ‹ 아이콘 [뒤로] 버튼 · 가운데 제목 · 오른쪽 × 버튼 표시 (High fi 기준)
 * [onBack]이 없으면 [뒤로] 버튼 없이, [onClose]가 없으면 × 버튼 없이 표시
 */
@Composable
internal fun ItdamTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    windowInsets: WindowInsets = WindowInsets.statusBars,
) {
    val hasButton = onBack != null || onClose != null
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                .heightIn(min = MinTouchSize)
                // 버튼이 있으면 아이콘을 48dp 누르는 영역 가운데에 두어, 아이콘이 High fi처럼 화면 끝에서 24dp쯤에 오도록 xs만 띄움
                .padding(horizontal = if (hasButton) ItdamTheme.spacing.xs else ItdamTheme.spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 제목을 화면 가운데에 두면서 버튼과 겹치지 않도록 버튼이 한쪽에만 있으면 반대쪽에 같은 폭의 빈 자리를 둠
        when {
            onBack != null -> BarButton(R.drawable.ic_back, BACK_TEXT, onClick = onBack)
            hasButton -> EmptyBarButton()
        }
        Text(
            text = title,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
        )
        when {
            onClose != null -> BarButton(R.drawable.ic_close, CLOSE_TEXT, onClick = onClose)
            hasButton -> EmptyBarButton()
        }
    }
}

@Composable
private fun BarButton(
    @DrawableRes iconRes: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier =
            modifier
                .size(MinTouchSize)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = ItdamTheme.colors.iconDefault,
            modifier = Modifier.size(BarIconSize),
        )
    }
}

/** 버튼과 같은 폭의 보이지 않는 빈 자리 */
@Composable
private fun EmptyBarButton() {
    BarButton(
        iconRes = R.drawable.ic_back,
        description = BACK_TEXT,
        onClick = {},
        enabled = false,
        modifier =
            Modifier
                .alpha(TRANSPARENT_ALPHA)
                .clearAndSetSemantics {},
    )
}

private const val PREVIEW_TITLE = "기본 정보"
private const val PREVIEW_LONG_TITLE = "약봉투 내용이 맞나요? 아주 긴 제목"

@ComponentPreviews
@Composable
private fun ItdamTopBarPreview() {
    ComponentPreviewSurface {
        ItdamTopBar(title = PREVIEW_TITLE, onBack = {}, windowInsets = PreviewWindowInsets)
        ItdamTopBar(title = PREVIEW_TITLE, windowInsets = PreviewWindowInsets)
        ItdamTopBar(title = PREVIEW_LONG_TITLE, onBack = {}, windowInsets = PreviewWindowInsets)
        ItdamTopBar(title = PREVIEW_TITLE, onBack = {}, onClose = {}, windowInsets = PreviewWindowInsets)
        ItdamTopBar(title = PREVIEW_TITLE, onClose = {}, windowInsets = PreviewWindowInsets)
    }
}
