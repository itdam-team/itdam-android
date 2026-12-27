package com.itdam.app.feature.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.SkeletonBlock
import com.itdam.app.designsystem.component.SkeletonButton
import com.itdam.app.designsystem.component.SkeletonCard
import com.itdam.app.designsystem.component.SkeletonChips
import com.itdam.app.designsystem.component.SkeletonField
import com.itdam.app.designsystem.component.SkeletonText
import com.itdam.app.designsystem.theme.ItdamTheme

/** 복약 체크의 시간대 하나 자리, 시간대 제목 · 동그라미와 묶음 한 줄, 02-01 홈과 04-01 복약 기록의 뼈대 안에서 쓰고 [titleSpacing]은 제목 아래 간격 */
@Composable
internal fun TimeSlotSkeleton(titleSpacing: Dp = ItdamTheme.spacing.md) {
    Row(modifier = Modifier.fillMaxWidth().heightIn(min = MinTouchSize), verticalAlignment = Alignment.CenterVertically) {
        SkeletonText(style = ItdamTheme.typography.medium16, modifier = Modifier.width(TimeSlotNameWidth))
        Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        SkeletonBlock(modifier = Modifier.size(BundleCircleSize), shape = CircleShape)
    }
    Spacer(modifier = Modifier.height(titleSpacing))
    SkeletonBlock(
        modifier = Modifier.fillMaxWidth().height(MinTouchSize + ItdamTheme.spacing.xs * 2),
        shape = RoundedCornerShape(ItdamTheme.radius.xl),
    )
}

/** 04-01 복약 기록의 고른 날짜를 불러오는 동안 두는 뼈대, 시간대마다 테두리 상자 */
@Composable
internal fun MedicationRecordSkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    ItdamSkeleton(modifier = modifier, isOnTintedSurface = true, verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
        repeat(TIME_SLOT_COUNT) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .border(BorderWidth, ItdamTheme.colors.borderDefault, RoundedCornerShape(ItdamTheme.radius.xxl))
                        .padding(start = spacing.xl, top = spacing.sm, end = spacing.xl, bottom = spacing.xl),
            ) { TimeSlotSkeleton(titleSpacing = spacing.xxs) }
        }
    }
}

/** 04-02 먹는 약을 불러오는 동안 두는 뼈대, 제목과 묶음 줄 */
@Composable
internal fun MedicationListSkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    val typography = ItdamTheme.typography
    ItdamSkeleton(
        modifier = modifier,
        isOnTintedSurface = true,
        contentPadding = PaddingValues(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        SkeletonText(style = typography.semiBold20, modifier = Modifier.fillMaxWidth(LIST_TITLE_WIDTH_FRACTION))
        repeat(BUNDLE_COUNT) {
            SkeletonCard(
                shape = RoundedCornerShape(ItdamTheme.radius.xxl),
                contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBlock(modifier = Modifier.size(PillCircleSize), shape = CircleShape)
                    Column(
                        modifier = Modifier.weight(FILL_REMAINING_WEIGHT).padding(vertical = spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        SkeletonText(style = typography.semiBold16, modifier = Modifier.fillMaxWidth(BUNDLE_NAME_WIDTH_FRACTION))
                        SkeletonText(style = typography.medium12, modifier = Modifier.fillMaxWidth(BUNDLE_DATE_WIDTH_FRACTION))
                    }
                }
            }
        }
    }
}

/** 04-05 약봉투 내용 확인을 불러오는 동안 두는 뼈대, 묶음 이름 · 시작한 날 칸, 복약 알림 질문과 약 목록 */
@Composable
internal fun MedicationConfirmSkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    ItdamSkeleton(
        modifier = modifier,
        contentPadding = PaddingValues(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.xl),
    ) {
        repeat(CONFIRM_FIELD_COUNT) { SkeletonField() }
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.fillMaxWidth(QUESTION_WIDTH_FRACTION))
            SkeletonChips(widths = NotificationChipWidths)
        }
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.width(TimeSlotNameWidth * 2))
            SkeletonCard(
                shape = RoundedCornerShape(ItdamTheme.radius.md),
                hasBorder = true,
                contentPadding = PaddingValues(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                repeat(MEDICATION_COUNT) {
                    SkeletonText(style = ItdamTheme.typography.medium16, modifier = Modifier.fillMaxWidth(BUNDLE_NAME_WIDTH_FRACTION))
                }
            }
            SkeletonButton()
        }
    }
}

private const val TIME_SLOT_COUNT = 2
private const val BUNDLE_COUNT = 4
private const val CONFIRM_FIELD_COUNT = 2
private const val MEDICATION_COUNT = 3
private const val LIST_TITLE_WIDTH_FRACTION = 0.5f
private const val BUNDLE_NAME_WIDTH_FRACTION = 0.6f
private const val BUNDLE_DATE_WIDTH_FRACTION = 0.4f
private const val QUESTION_WIDTH_FRACTION = 0.5f
private val TimeSlotNameWidth = 48.dp
private val NotificationChipWidths = listOf(80.dp, 96.dp)

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun MedicationSkeletonsPreviewContent() {
    ItdamTheme {
        Column {
            Column(modifier = Modifier.background(ItdamTheme.colors.bgCanvas)) {
                MedicationRecordSkeleton(modifier = Modifier.padding(ItdamTheme.spacing.lg))
                MedicationListSkeleton()
            }
            Column(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) { MedicationConfirmSkeleton() }
        }
    }
}

@Preview
@Composable
private fun MedicationSkeletonsPreview() {
    MedicationSkeletonsPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun MedicationSkeletonsLargeFontPreview() {
    MedicationSkeletonsPreviewContent()
}
