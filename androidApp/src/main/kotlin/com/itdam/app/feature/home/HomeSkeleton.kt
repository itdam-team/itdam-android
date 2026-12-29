package com.itdam.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.SkeletonAppearance
import com.itdam.app.designsystem.component.SkeletonButton
import com.itdam.app.designsystem.component.SkeletonCard
import com.itdam.app.designsystem.component.SkeletonTags
import com.itdam.app.designsystem.component.SkeletonText
import com.itdam.app.designsystem.component.rememberSkeletonAppearance
import com.itdam.app.designsystem.component.skeletonBoxHeight
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.feature.medication.TimeSlotSkeleton

/** 02-01 홈의 달력 아래를 불러오는 동안 두는 뼈대, 진료 구역과 약 구역, [appearance]는 뒤이어 나오는 약 구역의 뼈대와 함께 씀 */
@Composable
internal fun HomeSkeleton(
    modifier: Modifier = Modifier,
    appearance: SkeletonAppearance = rememberSkeletonAppearance(),
) {
    val spacing = ItdamTheme.spacing
    ItdamSkeleton(
        modifier = modifier,
        isOnTintedSurface = true,
        contentPadding = PaddingValues(start = spacing.xl, top = PanelToSectionSpacing, end = spacing.xl),
        appearance = appearance,
    ) {
        SectionTitleSkeleton()
        Spacer(modifier = Modifier.height(TitleToCardSpacing))
        VisitCardSkeleton()
        Spacer(modifier = Modifier.height(SectionSpacing))
        SectionTitleSkeleton()
        Spacer(modifier = Modifier.height(TitleToCardSpacing))
        SkeletonCard(
            shape = RoundedCornerShape(ItdamTheme.radius.xxl),
            contentPadding = PaddingValues(start = spacing.xl, top = spacing.sm, end = spacing.xl, bottom = spacing.xl),
        ) { TimeSlotSkeleton() }
    }
}

/** 구역 제목 줄 자리, 높이는 옆의 이동 글자가 눌리는 높이와 같음 */
@Composable
private fun SectionTitleSkeleton() {
    Box(modifier = Modifier.heightIn(min = MinTouchSize), contentAlignment = Alignment.CenterStart) {
        SkeletonText(style = ItdamTheme.typography.semiBold20, modifier = Modifier.fillMaxWidth(TITLE_WIDTH_FRACTION))
    }
}

/** 진료 카드 자리, 02-01 홈과 03-01 진료 전체보기에서 씀 */
@Composable
internal fun VisitCardSkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    val typography = ItdamTheme.typography
    SkeletonCard(shape = RoundedCornerShape(ItdamTheme.radius.xxl), modifier = modifier) {
        SkeletonTags(widths = listOf(DaysLeftChipWidth), height = skeletonBoxHeight(typography.medium12, verticalPadding = 0.dp))
        Spacer(modifier = Modifier.height(spacing.sm))
        SkeletonText(style = typography.semiBold24, modifier = Modifier.fillMaxWidth(HOSPITAL_WIDTH_FRACTION))
        Spacer(modifier = Modifier.height(spacing.xs))
        SkeletonText(style = typography.semiBold16, modifier = Modifier.fillMaxWidth(DATE_WIDTH_FRACTION))
        Spacer(modifier = Modifier.height(spacing.xl))
        SkeletonButton()
    }
}

private const val TITLE_WIDTH_FRACTION = 0.6f
private const val HOSPITAL_WIDTH_FRACTION = 0.4f
private const val DATE_WIDTH_FRACTION = 0.65f
private val DaysLeftChipWidth = 40.dp

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun HomeSkeletonPreviewContent() {
    ItdamTheme {
        Column(modifier = Modifier.background(ItdamTheme.colors.bgCanvas)) { HomeSkeleton() }
    }
}

@Preview
@Composable
private fun HomeSkeletonPreview() {
    HomeSkeletonPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun HomeSkeletonLargeFontPreview() {
    HomeSkeletonPreviewContent()
}
