package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.itdam.app.designsystem.theme.ItdamTheme

/** 테두리 카드, 흰 바탕 안에 [content]를 세로로 나열하고 [onClick]이 있으면 카드 전체를 누를 수 있음 */
@Composable
internal fun ItdamCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)

    Column(
        modifier =
            modifier
                .clip(shape)
                .background(ItdamTheme.colors.bgSurface, shape)
                .border(BorderWidth, ItdamTheme.colors.borderStrong, shape)
                .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
                .padding(ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        content = content,
    )
}

private const val PREVIEW_STATUS = "진료 전"
private const val PREVIEW_DATE = "11월 22일 일요일 · 오후 2시"
private const val PREVIEW_PLACE = "예시내과 · 내과"

@ComponentPreviews
@Composable
private fun ItdamCardPreview() {
    ComponentPreviewSurface {
        ItdamCard(modifier = Modifier.fillMaxWidth()) {
            Text(text = PREVIEW_STATUS, style = ItdamTheme.typography.semiBold14, color = ItdamTheme.colors.textPrimary)
            Text(text = PREVIEW_DATE, style = ItdamTheme.typography.semiBold20, color = ItdamTheme.colors.textPrimary)
            Text(text = PREVIEW_PLACE, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
        }
    }
}
