package com.itdam.app.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** 잇담 앱 테마. 색·글자·모양 값은 임시이며 디자인 시스템이 나오면 토큰 값만 교체한다. */
@Composable
internal fun ItdamTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ItdamDarkColorScheme else ItdamLightColorScheme,
        typography = ItdamTypography,
        shapes = ItdamShapes,
        content = content,
    )
}
