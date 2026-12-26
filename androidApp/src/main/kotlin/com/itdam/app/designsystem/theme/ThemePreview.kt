package com.itdam.app.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// 디자인 시스템 값을 피그마 디자인 시스템 프레임과 나란히 비교하기 위한 Preview 전용 파일

private const val LARGE_FONT_SCALE = 2f
private const val SAMPLE_TEXT = "잇담 가나다 Aa 123"
private const val COLOR_TITLE = "용도별 색"
private const val TEXT_TITLE = "글자"
private const val RADIUS_TITLE = "모서리"
private const val SPACING_TITLE = "간격"

private val SampleSize = 40.dp
private val SampleBorderWidth = 1.dp

@Composable
private fun colorSamples(): List<Pair<String, Color>> =
    with(ItdamTheme.colors) {
        listOf(
            "bg/accent" to bgAccent,
            "bg/accent-subtle" to bgAccentSubtle,
            "bg/brand" to bgBrand,
            "bg/brand-pressed" to bgBrandPressed,
            "bg/brand-subtle" to bgBrandSubtle,
            "bg/canvas" to bgCanvas,
            "bg/disabled" to bgDisabled,
            "bg/inverse" to bgInverse,
            "bg/surface" to bgSurface,
            "bg/surface-subtle" to bgSurfaceSubtle,
            "border/brand" to borderBrand,
            "border/default" to borderDefault,
            "border/error" to borderError,
            "border/strong" to borderStrong,
            "icon/brand" to iconBrand,
            "icon/default" to iconDefault,
            "icon/on-color" to iconOnColor,
            "icon/secondary" to iconSecondary,
            "text/brand" to textBrand,
            "text/disabled" to textDisabled,
            "text/error" to textError,
            "text/on-color" to textOnColor,
            "text/primary" to textPrimary,
            "text/secondary" to textSecondary,
            "text/tertiary" to textTertiary,
        )
    }

@Composable
private fun textSamples(): List<Pair<String, TextStyle>> =
    with(ItdamTheme.typography) {
        listOf(
            "Regular/12" to regular12,
            "Regular/14" to regular14,
            "Regular/16" to regular16,
            "Regular/20" to regular20,
            "Regular/24" to regular24,
            "Medium/10" to medium10,
            "Medium/12" to medium12,
            "Medium/14" to medium14,
            "Medium/16" to medium16,
            "SemiBold/12" to semiBold12,
            "SemiBold/14" to semiBold14,
            "SemiBold/16" to semiBold16,
            "SemiBold/20" to semiBold20,
            "SemiBold/24" to semiBold24,
        )
    }

@Composable
private fun radiusSamples(): List<Pair<String, Dp>> =
    with(ItdamTheme.radius) {
        listOf(
            "radius/xs" to xs,
            "radius/sm" to sm,
            "radius/md" to md,
            "radius/lg" to lg,
            "radius/xl" to xl,
            "radius/2xl" to xxl,
            "radius/full" to full,
        )
    }

@Composable
private fun spacingSamples(): List<Pair<String, Dp>> =
    with(ItdamTheme.spacing) {
        listOf(
            "spacing/2xs" to xxs,
            "spacing/xs" to xs,
            "spacing/sm" to sm,
            "spacing/md" to md,
            "spacing/lg" to lg,
            "spacing/xl" to xl,
        )
    }

@Composable
private fun ThemeSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .background(ItdamTheme.colors.bgCanvas)
                .padding(ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        Text(text = title, style = ItdamTheme.typography.semiBold20, color = ItdamTheme.colors.textPrimary)
        content()
    }
}

@Composable
private fun SampleRow(
    name: String,
    sample: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        sample()
        Text(text = name, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
    }
}

@Composable
private fun ColorValues() {
    ThemeSection(title = COLOR_TITLE) {
        colorSamples().forEach { (name, color) ->
            SampleRow(name = name) {
                Box(
                    modifier =
                        Modifier
                            .size(SampleSize)
                            .background(color, RoundedCornerShape(ItdamTheme.radius.xs))
                            .border(SampleBorderWidth, ItdamTheme.colors.borderDefault, RoundedCornerShape(ItdamTheme.radius.xs)),
                )
            }
        }
    }
}

@Composable
private fun TextValues() {
    ThemeSection(title = TEXT_TITLE) {
        textSamples().forEach { (name, style) ->
            Text(text = "$name  $SAMPLE_TEXT", style = style, color = ItdamTheme.colors.textPrimary)
        }
    }
}

@Composable
private fun RadiusAndSpacingValues() {
    ThemeSection(title = RADIUS_TITLE) {
        radiusSamples().forEach { (name, radius) ->
            SampleRow(name = name) {
                Box(
                    modifier =
                        Modifier
                            .size(SampleSize)
                            .background(ItdamTheme.colors.bgBrand, RoundedCornerShape(radius)),
                )
            }
        }
    }
    ThemeSection(title = SPACING_TITLE) {
        spacingSamples().forEach { (name, spacing) ->
            SampleRow(name = name) {
                Box(
                    modifier =
                        Modifier
                            .width(spacing)
                            .height(SampleSize)
                            .background(ItdamTheme.colors.bgBrand),
                )
            }
        }
    }
}

@Preview
@Composable
private fun ColorValuesPreview() {
    ItdamTheme { ColorValues() }
}

@Preview
@Composable
private fun TextValuesPreview() {
    ItdamTheme { TextValues() }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun TextValuesLargeFontPreview() {
    ItdamTheme { TextValues() }
}

@Preview
@Composable
private fun RadiusAndSpacingValuesPreview() {
    ItdamTheme { Column { RadiusAndSpacingValues() } }
}
