package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.theme.ItdamTheme

private const val LARGE_FONT_SCALE = 2f

/** 공용 부품 Preview 묶음, 기본 글자 크기와 글자 크기 2배를 함께 표시 */
@Preview(name = "기본")
@Preview(name = "글자 크기 2배", fontScale = LARGE_FONT_SCALE)
internal annotation class ComponentPreviews

/** 공용 부품 Preview의 바탕, 화면 바탕색(bg/canvas) 위에 부품을 세로로 나열 */
@Composable
internal fun ComponentPreviewSurface(content: @Composable () -> Unit) {
    ItdamTheme {
        Column(
            modifier =
                Modifier
                    .background(ItdamTheme.colors.bgCanvas)
                    .padding(ItdamTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
        ) {
            content()
        }
    }
}
