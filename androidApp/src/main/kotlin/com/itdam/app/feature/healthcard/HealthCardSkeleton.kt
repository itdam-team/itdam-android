package com.itdam.app.feature.healthcard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.SkeletonAppearance
import com.itdam.app.designsystem.component.SkeletonBlock
import com.itdam.app.designsystem.component.SkeletonCard
import com.itdam.app.designsystem.component.SkeletonTags
import com.itdam.app.designsystem.component.SkeletonText
import com.itdam.app.designsystem.component.rememberSkeletonAppearance
import com.itdam.app.designsystem.component.skeletonBoxHeight
import com.itdam.app.designsystem.theme.HealthCardTopColor
import com.itdam.app.designsystem.theme.ItdamTheme

/** 05-01 건강 카드 시트를 불러오는 동안 두는 뼈대, 기본 정보 · 문진 요약 카드와 QR 카드, [appearance]는 뒤이어 나오는 QR 자리의 뼈대와 함께 씀 */
@Composable
internal fun HealthCardSkeleton(
    modifier: Modifier = Modifier,
    appearance: SkeletonAppearance = rememberSkeletonAppearance(),
) {
    val spacing = ItdamTheme.spacing
    val cardShape = RoundedCornerShape(ItdamTheme.radius.xxl)
    ItdamSkeleton(
        modifier = modifier,
        isOnTintedSurface = true,
        contentPadding = PaddingValues(start = spacing.xl, top = spacing.sm, end = spacing.xl, bottom = spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
        appearance = appearance,
    ) {
        SkeletonCard(shape = cardShape, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SkeletonText(style = ItdamTheme.typography.medium12, modifier = Modifier.fillMaxWidth(BASIC_INFO_WIDTH_FRACTION))
            SectionChipWidths.forEach { widths -> SectionSkeleton(chipWidths = widths) }
        }
        SkeletonCard(shape = cardShape) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xl)) {
                SkeletonBlock(modifier = Modifier.size(SmallQrSize))
                Column(
                    modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    SkeletonText(style = ItdamTheme.typography.semiBold16, modifier = Modifier.fillMaxWidth())
                    SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.fillMaxWidth())
                    SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.fillMaxWidth(LINK_WIDTH_FRACTION))
                }
            }
        }
    }
}

/** 문진 요약 구역 하나 자리, 작은 제목과 칩 */
@Composable
private fun SectionSkeleton(chipWidths: List<Dp>) {
    val typography = ItdamTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
        SkeletonText(style = typography.medium12, modifier = Modifier.fillMaxWidth(SECTION_TITLE_WIDTH_FRACTION))
        SkeletonTags(widths = chipWidths, height = skeletonBoxHeight(typography.medium12, verticalPadding = ItdamTheme.spacing.xs))
    }
}

private const val BASIC_INFO_WIDTH_FRACTION = 0.5f
private const val SECTION_TITLE_WIDTH_FRACTION = 0.25f
private const val LINK_WIDTH_FRACTION = 0.5f

/** 진단받은 병 · 약 반응 · 수술과 입원 · 먹는 약 */
private val SectionChipWidths = listOf(listOf(72.dp, 88.dp), listOf(80.dp), listOf(96.dp), listOf(80.dp, 72.dp, 88.dp))

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun HealthCardSkeletonPreviewContent() {
    ItdamTheme {
        Column(modifier = Modifier.background(HealthCardTopColor)) { HealthCardSkeleton() }
    }
}

@Preview
@Composable
private fun HealthCardSkeletonPreview() {
    HealthCardSkeletonPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun HealthCardSkeletonLargeFontPreview() {
    HealthCardSkeletonPreviewContent()
}
