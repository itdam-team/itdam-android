package com.itdam.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamSettingCard
import com.itdam.app.designsystem.component.ItdamSettingDivider
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.SkeletonBlock
import com.itdam.app.designsystem.component.SkeletonCard
import com.itdam.app.designsystem.component.SkeletonChips
import com.itdam.app.designsystem.component.SkeletonParagraph
import com.itdam.app.designsystem.component.SkeletonText
import com.itdam.app.designsystem.component.ToggleTrackHeight
import com.itdam.app.designsystem.component.ToggleTrackWidth
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.HealthCardSharingItem

/** 06-03 알림 설정을 불러오는 동안 두는 뼈대, 켜고 끄는 줄 두 개, 복약 알림은 설명이 두 줄 */
@Composable
internal fun NotificationSettingsSkeleton(modifier: Modifier = Modifier) {
    ItdamSkeleton(modifier = modifier) {
        ItdamSettingCard {
            NotificationDescriptionLineCounts.forEachIndexed { index, lineCount ->
                if (index > 0) ItdamSettingDivider()
                Column(
                    modifier = Modifier.padding(vertical = ItdamTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
                ) {
                    ToggleRowSkeleton()
                    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
                        repeat(lineCount) {
                            SkeletonText(
                                style = ItdamTheme.typography.medium10,
                                modifier = Modifier.fillMaxWidth(DESCRIPTION_WIDTH_FRACTION),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 05-03 건강 카드 공개 설정을 불러오는 동안 두는 뼈대, 열람 동의 카드와 공개 항목 줄 */
@Composable
internal fun HealthCardSharingSkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    ItdamSkeleton(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        ItdamSettingCard {
            Column(modifier = Modifier.padding(vertical = spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                SkeletonText(style = ItdamTheme.typography.medium16, modifier = Modifier.fillMaxWidth(ROW_TITLE_WIDTH_FRACTION))
                SkeletonParagraph(lineCount = CONSENT_LINE_COUNT, style = ItdamTheme.typography.regular14)
            }
        }
        SkeletonText(style = ItdamTheme.typography.semiBold20, modifier = Modifier.fillMaxWidth(ROW_TITLE_WIDTH_FRACTION))
        ItdamSettingCard {
            repeat(HealthCardSharingItem.entries.size) { index ->
                if (index > 0) ItdamSettingDivider()
                ToggleRowSkeleton(modifier = Modifier.padding(vertical = spacing.lg))
            }
        }
    }
}

/** 06-04 알림을 불러오는 동안 두는 뼈대, 탭 칩과 알림 카드 */
@Composable
internal fun NotificationsSkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    ItdamSkeleton(
        modifier = modifier,
        isOnTintedSurface = true,
        contentPadding = PaddingValues(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        SkeletonChips(widths = NotificationTabWidths)
        repeat(NOTIFICATION_CARD_COUNT) { NotificationCardSkeleton() }
    }
}

/** 06-04 목록 끝에서 이어서 불러오는 동안 두는 알림 카드 하나의 뼈대 */
@Composable
internal fun MoreNotificationsSkeleton() {
    ItdamSkeleton(isOnTintedSurface = true, contentPadding = PaddingValues()) { NotificationCardSkeleton() }
}

@Composable
private fun NotificationCardSkeleton() {
    val spacing = ItdamTheme.spacing
    val typography = ItdamTheme.typography
    SkeletonCard(shape = RoundedCornerShape(ItdamTheme.radius.lg)) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            SkeletonBlock(modifier = Modifier.size(KindIconSize), shape = CircleShape)
            Column(
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SkeletonText(style = typography.medium14, modifier = Modifier.fillMaxWidth(DESCRIPTION_WIDTH_FRACTION))
                SkeletonText(style = typography.regular16, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** 이름과 오른쪽 토글 자리 */
@Composable
private fun ToggleRowSkeleton(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SkeletonText(style = ItdamTheme.typography.medium16, modifier = Modifier.width(RowTitleWidth))
        Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        SkeletonBlock(
            modifier = Modifier.size(ToggleTrackWidth, ToggleTrackHeight),
            shape = RoundedCornerShape(ItdamTheme.radius.full),
        )
    }
}

private const val NOTIFICATION_CARD_COUNT = 4
private const val CONSENT_LINE_COUNT = 2
private const val ROW_TITLE_WIDTH_FRACTION = 0.4f
private const val DESCRIPTION_WIDTH_FRACTION = 0.6f

/** 복약 알림 · 진료 관련 알림의 설명 줄 수 */
private val NotificationDescriptionLineCounts = listOf(2, 1)
private val RowTitleWidth = 96.dp
private val NotificationTabWidths = listOf(56.dp, 56.dp, 56.dp)

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun SettingsSkeletonsPreviewContent() {
    ItdamTheme {
        Column {
            Column(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) {
                NotificationSettingsSkeleton(modifier = Modifier.padding(ItdamTheme.spacing.xl))
                HealthCardSharingSkeleton()
            }
            Column(modifier = Modifier.background(ItdamTheme.colors.bgCanvas)) { NotificationsSkeleton() }
        }
    }
}

@Preview
@Composable
private fun SettingsSkeletonsPreview() {
    SettingsSkeletonsPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun SettingsSkeletonsLargeFontPreview() {
    SettingsSkeletonsPreviewContent()
}
