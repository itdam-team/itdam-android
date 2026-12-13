package com.itdam.app.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// 임시 - 디자인 시스템 나오면 값만 교체, 메인 색은 초록 계열
private val Green10 = Color(0xFF00210B)
private val Green20 = Color(0xFF003917)
private val Green30 = Color(0xFF005224)
private val Green40 = Color(0xFF1B6C36)
private val Green80 = Color(0xFF88D99A)
private val Green90 = Color(0xFFA4F6B4)

private val Sage10 = Color(0xFF0E1F12)
private val Sage20 = Color(0xFF233426)
private val Sage30 = Color(0xFF38493A)
private val Sage40 = Color(0xFF506352)
private val Sage80 = Color(0xFFB7CCB7)
private val Sage90 = Color(0xFFD3E8D2)

private val Teal10 = Color(0xFF001F26)
private val Teal20 = Color(0xFF003640)
private val Teal30 = Color(0xFF1F4D58)
private val Teal40 = Color(0xFF396571)
private val Teal80 = Color(0xFFA1CEDB)
private val Teal90 = Color(0xFFBDEAF7)

private val Neutral10 = Color(0xFF191C19)
private val Neutral90 = Color(0xFFE2E3DD)
private val Neutral99 = Color(0xFFFBFDF7)

internal val ItdamLightColorScheme =
    lightColorScheme(
        primary = Green40,
        onPrimary = Color.White,
        primaryContainer = Green90,
        onPrimaryContainer = Green10,
        secondary = Sage40,
        onSecondary = Color.White,
        secondaryContainer = Sage90,
        onSecondaryContainer = Sage10,
        tertiary = Teal40,
        onTertiary = Color.White,
        tertiaryContainer = Teal90,
        onTertiaryContainer = Teal10,
        background = Neutral99,
        onBackground = Neutral10,
        surface = Neutral99,
        onSurface = Neutral10,
    )

internal val ItdamDarkColorScheme =
    darkColorScheme(
        primary = Green80,
        onPrimary = Green20,
        primaryContainer = Green30,
        onPrimaryContainer = Green90,
        secondary = Sage80,
        onSecondary = Sage20,
        secondaryContainer = Sage30,
        onSecondaryContainer = Sage90,
        tertiary = Teal80,
        onTertiary = Teal20,
        tertiaryContainer = Teal30,
        onTertiaryContainer = Teal90,
        background = Neutral10,
        onBackground = Neutral90,
        surface = Neutral10,
        onSurface = Neutral90,
    )
