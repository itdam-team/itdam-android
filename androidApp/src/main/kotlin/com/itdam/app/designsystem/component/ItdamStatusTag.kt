package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 미응답 · 입력 완료 같은 작은 상태 표시 (High fi 체크리스트 기준)
 * [completed]가 참이면 옅은 브랜드 색 바탕, 아니면 옅은 회색 바탕
 * High fi 글자 · 모서리 10.7은 medium10 · md, 좌우 10.7은 md로 맞춤 (2026-12-15 사용자 결정)
 */
@Composable
internal fun ItdamStatusTag(
    text: String,
    modifier: Modifier = Modifier,
    completed: Boolean = false,
) {
    val colors = ItdamTheme.colors
    Text(
        text = text,
        style = ItdamTheme.typography.medium10,
        color = colors.textSecondary,
        modifier =
            modifier
                // High fi 입력 완료 바탕 #DFE9FF는 가장 가까운 bg/brand-subtle을 씀
                .background(if (completed) colors.bgBrandSubtle else colors.bgCanvas, RoundedCornerShape(ItdamTheme.radius.md))
                .padding(horizontal = ItdamTheme.spacing.md, vertical = ItdamTheme.spacing.xxs),
    )
}

private const val PREVIEW_WAITING = "미응답"
private const val PREVIEW_DONE = "입력 완료"

@ComponentPreviews
@Composable
private fun ItdamStatusTagPreview() {
    ComponentPreviewSurface {
        ItdamStatusTag(text = PREVIEW_WAITING)
        ItdamStatusTag(text = PREVIEW_DONE, completed = true)
    }
}
