package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 테두리가 있는 목록 한 줄, 왼쪽에 제목과 보조 글, 오른쪽 끝에 [trailing] 글자 표시
 * 줄끼리는 md 간격으로 띄워 쌓음
 * [showsArrow]가 참이면 맨 오른쪽에 › 화살표를 두어 누르면 다른 화면으로 간다는 것을 보임 (2026-12-14 사용자 결정)
 */
@Composable
internal fun ItdamListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: String? = null,
    onClick: (() -> Unit)? = null,
    showsArrow: Boolean = false,
) {
    val colors = ItdamTheme.colors
    val typography = ItdamTheme.typography
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)

    Row(
        modifier =
            modifier
                .heightIn(min = MinTouchSize)
                .clip(shape)
                .background(colors.bgSurface, shape)
                .border(BorderWidth, colors.borderStrong, shape)
                .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        Column(
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xxs),
        ) {
            Text(text = title, style = typography.semiBold16, color = colors.textPrimary)
            subtitle?.let { Text(text = it, style = typography.regular14, color = colors.textSecondary) }
        }
        trailing?.let { Text(text = it, style = typography.regular14, color = colors.textSecondary) }
        if (showsArrow) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.iconDefault,
                modifier = Modifier.size(ArrowIconSize),
            )
        }
    }
}

/** 오른쪽 화살표 크기, 피그마 27 ÷ 1.5 */
private val ArrowIconSize = 18.dp

private const val PREVIEW_TITLE = "10월 25일 · 예시내과"
private const val PREVIEW_SUBTITLE = "진료 요약 있음"
private const val PREVIEW_TRAILING = "요약 보기"

@ComponentPreviews
@Composable
private fun ItdamListRowPreview() {
    ComponentPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
            ItdamListRow(
                title = PREVIEW_TITLE,
                subtitle = PREVIEW_SUBTITLE,
                trailing = PREVIEW_TRAILING,
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
            )
            ItdamListRow(title = PREVIEW_TITLE, modifier = Modifier.fillMaxWidth())
            ItdamListRow(
                title = PREVIEW_TITLE,
                subtitle = PREVIEW_SUBTITLE,
                onClick = {},
                showsArrow = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
