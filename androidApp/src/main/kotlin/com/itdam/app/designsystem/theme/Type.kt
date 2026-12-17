package com.itdam.app.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.itdam.app.R

// 가변 글꼴 하나에 Thin(100)부터 Black(900)까지 9가지 굵기를 등록, 쓰는 곳에서는 FontWeight만 지정
private val PretendardWeights =
    listOf(
        FontWeight.Thin,
        FontWeight.ExtraLight,
        FontWeight.Light,
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
        FontWeight.ExtraBold,
        FontWeight.Black,
    )

/** 디자인 시스템 글꼴 Pretendard */
internal val Pretendard =
    FontFamily(
        PretendardWeights.map { weight ->
            Font(
                resId = R.font.pretendard_variable,
                weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        },
    )

// 시스템 글자 크기 설정을 따라가도록 글자 크기는 전부 sp 사용, dp로 바꾸지 않음
private val FontSize10 = 10.sp
private val FontSize12 = 12.sp
private val FontSize14 = 14.sp
private val FontSize16 = 16.sp
private val FontSize20 = 20.sp
private val FontSize24 = 24.sp

// 디자인 시스템 줄 높이 140%, 글자 크기에 비례하도록 em으로 지정
private val LineHeight140Percent = 1.4.em

// 피그마처럼 늘어난 줄 높이의 위아래에 여백을 똑같이 나눠 글자를 가운데에 둠
private val FigmaLineHeightStyle =
    LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    )

// 한글을 글자 단위가 아니라 띄어쓰기(어절) 단위로 줄바꿈, 안드로이드 13 미만은 지원하지 않아 글자 단위 그대로 (2026-12-17 사용자 결정)
// 어절 단위 줄바꿈은 글자의 언어가 한국어일 때만 동작해 기기 언어와 상관없이 한국어로 지정
private val KoreanPhraseLineBreak = LineBreak.Paragraph.copy(wordBreak = LineBreak.WordBreak.Phrase)
private val KoreanLocale = LocaleList("ko-KR")

private fun pretendardStyle(
    weight: FontWeight,
    size: TextUnit,
): TextStyle =
    TextStyle(
        fontFamily = Pretendard,
        fontWeight = weight,
        fontSize = size,
        lineHeight = LineHeight140Percent,
        lineHeightStyle = FigmaLineHeightStyle,
        lineBreak = KoreanPhraseLineBreak,
        localeList = KoreanLocale,
    )

/** 디자인 시스템 글자 스타일, 피그마 이름(예: SemiBold/20)을 굵기와 크기로 이어 쓴 이름 */
@Immutable
internal data class ItdamTypography(
    val regular12: TextStyle = pretendardStyle(FontWeight.Normal, FontSize12),
    val regular14: TextStyle = pretendardStyle(FontWeight.Normal, FontSize14),
    val regular16: TextStyle = pretendardStyle(FontWeight.Normal, FontSize16),
    val regular20: TextStyle = pretendardStyle(FontWeight.Normal, FontSize20),
    val regular24: TextStyle = pretendardStyle(FontWeight.Normal, FontSize24),
    val medium10: TextStyle = pretendardStyle(FontWeight.Medium, FontSize10),
    val medium12: TextStyle = pretendardStyle(FontWeight.Medium, FontSize12),
    val medium14: TextStyle = pretendardStyle(FontWeight.Medium, FontSize14),
    val medium16: TextStyle = pretendardStyle(FontWeight.Medium, FontSize16),
    val semiBold12: TextStyle = pretendardStyle(FontWeight.SemiBold, FontSize12),
    val semiBold14: TextStyle = pretendardStyle(FontWeight.SemiBold, FontSize14),
    val semiBold16: TextStyle = pretendardStyle(FontWeight.SemiBold, FontSize16),
    val semiBold20: TextStyle = pretendardStyle(FontWeight.SemiBold, FontSize20),
    val semiBold24: TextStyle = pretendardStyle(FontWeight.SemiBold, FontSize24),
)

internal val ItdamTextStyles = ItdamTypography()

// Material3 기본 부품이 쓰는 글자 칸에 디자인 시스템 글자 스타일을 연결 (2026-12-13 사용자 결정)
// 피그마에 값 없음, 2026-12-13 사용자 결정: display · headline 칸은 가장 큰 SemiBold/24를 씀
internal val ItdamMaterialTypography =
    Typography(
        displayLarge = ItdamTextStyles.semiBold24,
        displayMedium = ItdamTextStyles.semiBold24,
        displaySmall = ItdamTextStyles.semiBold24,
        headlineLarge = ItdamTextStyles.semiBold24,
        headlineMedium = ItdamTextStyles.semiBold24,
        headlineSmall = ItdamTextStyles.semiBold24,
        titleLarge = ItdamTextStyles.semiBold20,
        titleMedium = ItdamTextStyles.semiBold16,
        titleSmall = ItdamTextStyles.semiBold14,
        bodyLarge = ItdamTextStyles.regular16,
        bodyMedium = ItdamTextStyles.regular14,
        bodySmall = ItdamTextStyles.regular12,
        labelLarge = ItdamTextStyles.semiBold16,
        labelMedium = ItdamTextStyles.medium14,
        labelSmall = ItdamTextStyles.medium12,
    )
