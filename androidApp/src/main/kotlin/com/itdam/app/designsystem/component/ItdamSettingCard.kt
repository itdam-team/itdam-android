package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 설정 줄을 묶는 테두리 카드, 줄 사이에는 [ItdamSettingDivider]를 둠
 * High fi 모서리 15 · 안쪽 여백 15를 md · lg로 맞추고 위아래 여백은 줄마다 둠
 */
@Composable
internal fun ItdamSettingCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(ItdamTheme.colors.bgSurface, shape)
                .border(BorderWidth, ItdamTheme.colors.borderDefault, shape)
                .padding(horizontal = ItdamTheme.spacing.lg),
        content = content,
    )
}

/** [ItdamSettingCard] 안 줄 사이의 구분선 */
@Composable
internal fun ItdamSettingDivider() {
    HorizontalDivider(thickness = BorderWidth, color = DividerColor)
}

// High fi 구분선 #EEEEEE, 맞는 색 역할이 없어 원색을 씀
private val DividerColor = ItdamPalette.gray200

private const val PREVIEW_FIRST = "복약 알림"
private const val PREVIEW_SECOND = "진료 관련 알림"

@ComponentPreviews
@Composable
private fun ItdamSettingCardPreview() {
    ComponentPreviewSurface {
        ItdamSettingCard {
            Text(text = PREVIEW_FIRST, modifier = Modifier.padding(vertical = ItdamTheme.spacing.lg))
            ItdamSettingDivider()
            Text(text = PREVIEW_SECOND, modifier = Modifier.padding(vertical = ItdamTheme.spacing.lg))
        }
    }
}
