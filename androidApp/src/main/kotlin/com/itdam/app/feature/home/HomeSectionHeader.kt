package com.itdam.app.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 홈 구역 제목 줄, 왼쪽 제목(뒤에 [titleTrailing])과 오른쪽 『전체 ~ 보기 ›』 이동 글자
 * 한 줄에 다 들어가지 않으면 이동 글자만 아랫줄 오른쪽으로 내림 (2026-12-17 사용자 결정)
 * 제목과 이동 글자 사이는 [오늘] 버튼과 같은 간격 sm
 */
@Composable
internal fun HomeSectionHeader(
    title: String,
    linkText: String,
    onLinkClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleTrailing: (@Composable () -> Unit)? = null,
) {
    val headerGap = ItdamTheme.spacing.sm
    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = ItdamTheme.typography.semiBold20,
                    color = ItdamTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f, fill = false),
                )
                titleTrailing?.invoke()
            }
            Row(
                modifier =
                    Modifier
                        .heightIn(min = MinTouchSize)
                        .clickable(role = Role.Button, onClick = onLinkClick),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = linkText, style = ItdamTheme.typography.medium12, color = ItdamTheme.colors.textTertiary)
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = ItdamTheme.colors.iconSecondary,
                    modifier = Modifier.size(LinkIconSize),
                )
            }
        },
    ) { measurables, constraints ->
        val (titleMeasurable, linkMeasurable) = measurables
        val width = constraints.maxWidth
        val gap = headerGap.roundToPx()
        val link = linkMeasurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val fitsOneLine = titleMeasurable.maxIntrinsicWidth(constraints.maxHeight) + gap + link.width <= width
        if (fitsOneLine) {
            val title = titleMeasurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = width - gap - link.width))
            val height = maxOf(title.height, link.height)
            layout(width, height) {
                title.placeRelative(0, (height - title.height) / 2)
                link.placeRelative(width - link.width, (height - link.height) / 2)
            }
        } else {
            val title = titleMeasurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            layout(width, title.height + link.height) {
                title.placeRelative(0, 0)
                link.placeRelative(width - link.width, title.height)
            }
        }
    }
}

private val LinkIconSize = 14.dp
private const val PREVIEW_TITLE = "다음 진료까지 2일 남았어요"
private const val PREVIEW_LINK = "전체 일정 보기"

@ComponentPreviews
@Composable
private fun HomeSectionHeaderPreview() {
    ComponentPreviewSurface {
        HomeSectionHeader(title = PREVIEW_TITLE, linkText = PREVIEW_LINK, onLinkClick = {})
    }
}
