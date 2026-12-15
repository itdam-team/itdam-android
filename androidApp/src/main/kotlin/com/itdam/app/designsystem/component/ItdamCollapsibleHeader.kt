package com.itdam.app.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamTheme

// TalkBack이 머리글을 누르면 일어날 일로 읽는 이름 (2026-12-15 사용자 결정)
private const val EXPAND_LABEL = "펼치기"
private const val COLLAPSE_LABEL = "접기"

/** ∨ 아이콘 크기, High fi 24 */
private val ExpandIconSize = 24.dp

/** 펼쳤을 때 ∨를 ∧로 돌리는 각도 */
private const val EXPANDED_ROTATION = 180f
private const val COLLAPSED_ROTATION = 0f

/**
 * 이름과 ∨ 아이콘을 둔 머리글, 누르면 아래 [content]를 접고 펼침 (High fi 섹션 머리글 기준)
 * 접혀 있으면 ∨, 펼쳐져 있으면 ∧ 표시 (2026-12-15 사용자 결정)
 */
@Composable
internal fun ItdamCollapsibleHeader(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        // High fi 머리글과 아래 내용 사이 20
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchSize)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (expanded) COLLAPSE_LABEL else EXPAND_LABEL,
                        onClick = { onExpandedChange(!expanded) },
                    ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            Text(
                text = title,
                style = ItdamTheme.typography.medium14,
                color = ItdamTheme.colors.textSecondary,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            Icon(
                painter = painterResource(R.drawable.ic_expand),
                contentDescription = null,
                tint = ItdamTheme.colors.iconDefault,
                modifier =
                    Modifier
                        .size(ExpandIconSize)
                        .rotate(if (expanded) EXPANDED_ROTATION else COLLAPSED_ROTATION),
            )
        }
        if (expanded) content()
    }
}

private const val PREVIEW_TITLE = "수술 이력"
private const val PREVIEW_CONTENT = "펼쳤을 때 보이는 내용"

@ComponentPreviews
@Composable
private fun ItdamCollapsibleHeaderPreview() {
    ComponentPreviewSurface {
        var expanded by remember { mutableStateOf(true) }
        ItdamCollapsibleHeader(title = PREVIEW_TITLE, expanded = expanded, onExpandedChange = { expanded = it }) {
            Text(text = PREVIEW_CONTENT, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textPrimary)
        }
        ItdamCollapsibleHeader(title = PREVIEW_TITLE, expanded = false, onExpandedChange = {}) {}
    }
}
