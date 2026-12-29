package com.itdam.app.designsystem.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** 디자인 시스템(잇담 DS) 원색표, 화면에서는 [ItdamColors]를 쓰고 원색이 직접 필요할 때만 사용 */
internal object ItdamPalette {
    val white = Color(0xFFFFFFFF)

    val gray100 = Color(0xFFF4F5F8)
    val gray200 = Color(0xFFEEEEEE)
    val gray300 = Color(0xFFD3D4DA)
    val gray400 = Color(0xFFA3A3A3)
    val gray500 = Color(0xFF858585)
    val gray600 = Color(0xFF767676)
    val gray700 = Color(0xFF4E505B)
    val gray800 = Color(0xFF2C2C2C)
    val gray900 = Color(0xFF111111)
    val gray950 = Color(0xFF21212F)

    val primary50 = Color(0xFFE4EDFC)
    val primary100 = Color(0xFFBFD7FF)
    val primary200 = Color(0xFF9EC2FF)
    val primary300 = Color(0xFF78AAFF)
    val primary400 = Color(0xFF4188FE)
    val primary500 = Color(0xFF0A63FD)

    val secondary50 = Color(0xFFFFFBE6)
    val secondary100 = Color(0xFFFDF0CC)
    val secondary200 = Color(0xFFFCE199)
    val secondary300 = Color(0xFFFAD266)
    val secondary400 = Color(0xFFF9C332)
    val secondary500 = Color(0xFFF8B400)

    val red500 = Color(0xFFE5484D)
}

/**
 * 홈의 건강 카드 바 바탕, 건강 카드 시트와 QR 바로가기 시트의 위쪽 바탕
 * 디자인 시스템에 없는 색이라 High fi 건강 카드 바의 값을 그대로 씀
 */
internal val HealthCardTopColor = Color(0xFFCCDFFF)

/** 디자인 시스템 용도별 색, 피그마 이름(예: text/tertiary)에서 / · - 를 빼고 이어 쓴 이름 */
@Immutable
internal data class ItdamColors(
    val bgAccent: Color,
    val bgAccentSubtle: Color,
    val bgBrand: Color,
    val bgBrandPressed: Color,
    val bgBrandSubtle: Color,
    val bgCanvas: Color,
    val bgDisabled: Color,
    val bgInverse: Color,
    val bgSurface: Color,
    val bgSurfaceSubtle: Color,
    val borderBrand: Color,
    val borderDefault: Color,
    val borderError: Color,
    val borderStrong: Color,
    val iconBrand: Color,
    val iconDefault: Color,
    val iconOnColor: Color,
    val iconSecondary: Color,
    val textBrand: Color,
    val textDisabled: Color,
    val textError: Color,
    val textOnColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
)

// 디자인 시스템에 라이트 모드만 있어 다크 색은 두지 않음
internal val ItdamLightColors =
    ItdamColors(
        bgAccent = ItdamPalette.secondary500,
        bgAccentSubtle = ItdamPalette.secondary50,
        bgBrand = ItdamPalette.primary500,
        bgBrandPressed = ItdamPalette.primary400,
        bgBrandSubtle = ItdamPalette.primary50,
        bgCanvas = ItdamPalette.gray100,
        bgDisabled = ItdamPalette.gray500,
        bgInverse = ItdamPalette.gray950,
        bgSurface = ItdamPalette.white,
        bgSurfaceSubtle = ItdamPalette.gray200,
        borderBrand = ItdamPalette.primary500,
        borderDefault = ItdamPalette.gray300,
        borderError = ItdamPalette.red500,
        borderStrong = ItdamPalette.gray400,
        iconBrand = ItdamPalette.primary500,
        iconDefault = ItdamPalette.gray900,
        iconOnColor = ItdamPalette.white,
        iconSecondary = ItdamPalette.gray600,
        textBrand = ItdamPalette.primary500,
        textDisabled = ItdamPalette.gray400,
        textError = ItdamPalette.red500,
        textOnColor = ItdamPalette.white,
        textPrimary = ItdamPalette.gray900,
        textSecondary = ItdamPalette.gray700,
        textTertiary = ItdamPalette.gray600,
    )

// Material3 기본 부품이 쓰는 색 칸에 디자인 시스템 색을 연결
// 피그마에 값 없음: onSecondary · onSecondaryContainer, inversePrimary, tertiary 계열
// errorContainer · onErrorContainer, scrim, surfaceTint는 Material 기본값 유지
internal val ItdamLightColorScheme =
    lightColorScheme(
        primary = ItdamLightColors.bgBrand,
        onPrimary = ItdamLightColors.textOnColor,
        primaryContainer = ItdamLightColors.bgBrandSubtle,
        onPrimaryContainer = ItdamLightColors.textBrand,
        inversePrimary = ItdamPalette.primary200,
        secondary = ItdamLightColors.bgAccent,
        onSecondary = ItdamLightColors.textPrimary,
        secondaryContainer = ItdamLightColors.bgAccentSubtle,
        onSecondaryContainer = ItdamLightColors.textPrimary,
        tertiary = ItdamLightColors.bgAccent,
        onTertiary = ItdamLightColors.textPrimary,
        tertiaryContainer = ItdamLightColors.bgAccentSubtle,
        onTertiaryContainer = ItdamLightColors.textPrimary,
        background = ItdamLightColors.bgCanvas,
        onBackground = ItdamLightColors.textPrimary,
        surface = ItdamLightColors.bgSurface,
        onSurface = ItdamLightColors.textPrimary,
        surfaceVariant = ItdamLightColors.bgSurfaceSubtle,
        onSurfaceVariant = ItdamLightColors.textSecondary,
        inverseSurface = ItdamLightColors.bgInverse,
        inverseOnSurface = ItdamLightColors.textOnColor,
        error = ItdamLightColors.textError,
        onError = ItdamLightColors.textOnColor,
        outline = ItdamLightColors.borderStrong,
        outlineVariant = ItdamLightColors.borderDefault,
        surfaceBright = ItdamLightColors.bgSurface,
        surfaceContainer = ItdamLightColors.bgSurface,
        surfaceContainerHigh = ItdamLightColors.bgSurface,
        surfaceContainerHighest = ItdamLightColors.bgSurface,
        surfaceContainerLow = ItdamLightColors.bgSurface,
        surfaceContainerLowest = ItdamLightColors.bgSurface,
        surfaceDim = ItdamLightColors.bgSurfaceSubtle,
    )
