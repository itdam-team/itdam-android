package com.itdam.app.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalItdamColors = staticCompositionLocalOf { ItdamLightColors }
private val LocalItdamTypography = staticCompositionLocalOf { ItdamTextStyles }
private val LocalItdamRadius = staticCompositionLocalOf { ItdamRadiusValues }
private val LocalItdamSpacing = staticCompositionLocalOf { ItdamSpacingValues }

/** 잇담 앱 테마, 디자인 시스템(잇담 DS) 값을 Material3 테마와 [ItdamTheme] 값으로 함께 제공 */
@Composable
internal fun ItdamTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalItdamColors provides ItdamLightColors,
        LocalItdamTypography provides ItdamTextStyles,
        LocalItdamRadius provides ItdamRadiusValues,
        LocalItdamSpacing provides ItdamSpacingValues,
    ) {
        MaterialTheme(
            colorScheme = ItdamLightColorScheme,
            typography = ItdamMaterialTypography,
            shapes = ItdamShapes,
            content = content,
        )
    }
}

/** 화면에서 디자인 시스템 값을 피그마 이름 그대로 꺼내 쓰는 곳 */
internal object ItdamTheme {
    val colors: ItdamColors
        @Composable
        @ReadOnlyComposable
        get() = LocalItdamColors.current

    val typography: ItdamTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalItdamTypography.current

    val radius: ItdamRadius
        @Composable
        @ReadOnlyComposable
        get() = LocalItdamRadius.current

    val spacing: ItdamSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalItdamSpacing.current
}
