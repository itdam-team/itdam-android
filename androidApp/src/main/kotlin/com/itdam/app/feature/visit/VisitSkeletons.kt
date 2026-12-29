package com.itdam.app.feature.visit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.SkeletonBlock
import com.itdam.app.designsystem.component.SkeletonCard
import com.itdam.app.designsystem.component.SkeletonChips
import com.itdam.app.designsystem.component.SkeletonField
import com.itdam.app.designsystem.component.SkeletonHeader
import com.itdam.app.designsystem.component.SkeletonTags
import com.itdam.app.designsystem.component.SkeletonText
import com.itdam.app.designsystem.component.skeletonBoxHeight
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.feature.home.VisitCardSkeleton

/** 03-01 진료 전체보기를 불러오는 동안 두는 뼈대, 칩 줄과 진료 카드 */
@Composable
internal fun VisitListSkeleton(modifier: Modifier = Modifier) {
    ItdamSkeleton(
        modifier = modifier,
        isOnTintedSurface = true,
        contentPadding = PaddingValues(ItdamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        SkeletonChips(widths = FilterChipWidths)
        repeat(VISIT_CARD_COUNT) { VisitCardSkeleton() }
    }
}

/** 03-04 진료 선택을 불러오는 동안 두는 뼈대, 제목과 고르는 카드 */
@Composable
internal fun VisitSelectSkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    val typography = ItdamTheme.typography
    ItdamSkeleton(
        modifier = modifier,
        contentPadding = PaddingValues(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        SkeletonHeader(modifier = Modifier.padding(start = spacing.xs, bottom = spacing.sm))
        repeat(SELECT_CARD_COUNT) {
            SkeletonCard(
                shape = RoundedCornerShape(ItdamTheme.radius.md),
                isTinted = true,
                contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SkeletonTags(widths = listOf(DaysLeftChipWidth), height = skeletonBoxHeight(typography.medium12, verticalPadding = 0.dp))
                SkeletonText(style = typography.semiBold16, modifier = Modifier.fillMaxWidth(CARD_TEXT_WIDTH_FRACTION))
            }
        }
    }
}

/** 03-02 진료 일정 입력을 불러오는 동안 두는 뼈대, 제목 · 입력 칸 · 병 칩 · 준비할 것 칸 */
@Composable
internal fun VisitScheduleSkeleton(modifier: Modifier = Modifier) {
    ItdamSkeleton(
        modifier = modifier,
        contentPadding = PaddingValues(ItdamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        SkeletonHeader(hasGuide = false)
        repeat(SCHEDULE_FIELD_COUNT) { SkeletonField() }
        LabeledChipsSkeleton()
        SkeletonField()
    }
}

/** 03-05 미리 적기를 불러오는 동안 두는 뼈대, 제목과 질문 · 메모 칸마다 오른쪽 아래 추가 버튼 */
@Composable
internal fun MemoWritingSkeleton(modifier: Modifier = Modifier) {
    ItdamSkeleton(
        modifier = modifier,
        contentPadding = PaddingValues(ItdamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        // 제목 아래만 구역 사이보다 넓음
        SkeletonHeader(modifier = Modifier.padding(bottom = ItdamTheme.spacing.xs), hasGuide = false)
        repeat(MEMO_SECTION_COUNT) {
            SkeletonField()
            SkeletonBlock(
                modifier = Modifier.align(Alignment.End).size(AddButtonWidth, MinTouchSize),
                shape = RoundedCornerShape(ItdamTheme.radius.md),
            )
        }
    }
}

/** 03-05 진료 중 화면을 불러오는 동안 두는 뼈대, 제목 · 안내와 질문 · 메모 상자 */
@Composable
internal fun MemoViewingSkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    ItdamSkeleton(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = spacing.xl, vertical = spacing.xl + spacing.xs),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        SkeletonHeader(modifier = Modifier.padding(bottom = spacing.sm))
        repeat(MEMO_SECTION_COUNT) {
            SkeletonCard(
                shape = RoundedCornerShape(ItdamTheme.radius.lg),
                hasBorder = true,
                contentPadding = PaddingValues(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                SkeletonText(style = ItdamTheme.typography.medium16, modifier = Modifier.width(LabelWidth))
                MemoLineWidthFractions.forEach { fraction ->
                    SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.fillMaxWidth(fraction))
                }
            }
        }
    }
}

/** 03-09 진료 요약을 불러오는 동안 두는 뼈대, 제목 · 들은 설명 칸 · 고르는 칩 두 묶음 */
@Composable
internal fun VisitSummarySkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    ItdamSkeleton(
        modifier = modifier,
        contentPadding = PaddingValues(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.xl + spacing.xs),
    ) {
        SkeletonHeader()
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.width(LabelWidth))
            SkeletonBlock(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(
                            skeletonBoxHeight(ItdamTheme.typography.medium16, verticalPadding = 0.dp) * HEARD_MIN_LINES + spacing.md * 2,
                        ),
                shape = RoundedCornerShape(ItdamTheme.radius.sm),
            )
        }
        repeat(SUMMARY_CHOICE_COUNT) { LabeledChipsSkeleton() }
    }
}

/** 03-02 일정 등록 완료를 불러오는 동안 두는 뼈대, 가운데 말풍선 · 그림 · 제목 · 안내와 일정 카드 */
@Composable
internal fun VisitScheduleDoneSkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    DoneSkeleton(modifier = modifier, hasBubble = true) {
        Spacer(modifier = Modifier.height(spacing.xl * 2))
        SkeletonCard(
            shape = RoundedCornerShape(ItdamTheme.radius.xxl),
            modifier = Modifier.padding(horizontal = spacing.xl + spacing.sm),
            isTinted = true,
            contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.xl),
        ) {
            SkeletonTags(
                widths = listOf(DoneTagWidth),
                height = skeletonBoxHeight(ItdamTheme.typography.medium12, verticalPadding = spacing.xxs),
            )
            Spacer(modifier = Modifier.height(spacing.xl + spacing.sm))
            Column(
                modifier = Modifier.padding(horizontal = spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                repeat(DONE_CARD_ROW_COUNT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.lg)) {
                        SkeletonText(style = ItdamTheme.typography.medium16, modifier = Modifier.width(LabelWidth))
                        SkeletonText(style = ItdamTheme.typography.semiBold16, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

/** 흐름을 마친 화면의 뼈대, 화면 가운데에 그림 · 제목 · 안내를 두고 [below]는 그 아래에 더 둘 내용, 그림 위에 말풍선이 있으면 [hasBubble]이 참 */
@Composable
internal fun DoneSkeleton(
    modifier: Modifier = Modifier,
    hasBubble: Boolean = false,
    below: @Composable ColumnScope.() -> Unit = {},
) {
    val spacing = ItdamTheme.spacing
    BoxWithConstraints(modifier = modifier) {
        ItdamSkeleton {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = this@BoxWithConstraints.maxHeight).padding(spacing.xl),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (hasBubble) {
                    SkeletonBlock(
                        modifier =
                            Modifier
                                .width(BubbleWidth)
                                .height(skeletonBoxHeight(ItdamTheme.typography.semiBold16, verticalPadding = spacing.sm)),
                        shape = RoundedCornerShape(ItdamTheme.radius.xl),
                    )
                    Spacer(modifier = Modifier.height(DoneBubbleTailHeight + spacing.lg))
                }
                SkeletonBlock(modifier = Modifier.size(PictureWidth, PictureHeight), shape = RoundedCornerShape(ItdamTheme.radius.xl))
                Spacer(modifier = Modifier.height(spacing.xl + spacing.xs))
                SkeletonText(style = ItdamTheme.typography.semiBold20, modifier = Modifier.fillMaxWidth(DONE_TITLE_WIDTH_FRACTION))
                Spacer(modifier = Modifier.height(spacing.sm))
                SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.fillMaxWidth(DONE_GUIDE_WIDTH_FRACTION))
                below()
            }
        }
    }
}

/** 이름표와 고르는 칩 줄 자리 */
@Composable
private fun LabeledChipsSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.width(LabelWidth * 2))
        SkeletonChips(widths = ChoiceChipWidths)
    }
}

private const val VISIT_CARD_COUNT = 3
private const val SELECT_CARD_COUNT = 3
private const val SCHEDULE_FIELD_COUNT = 3
private const val MEMO_SECTION_COUNT = 2
private const val SUMMARY_CHOICE_COUNT = 2
private const val DONE_CARD_ROW_COUNT = 2
private const val CARD_TEXT_WIDTH_FRACTION = 0.8f
private const val DONE_TITLE_WIDTH_FRACTION = 0.6f
private const val DONE_GUIDE_WIDTH_FRACTION = 0.5f
private val MemoLineWidthFractions = listOf(0.7f, 0.5f)
private val FilterChipWidths = listOf(72.dp, 56.dp, 68.dp, 92.dp)
private val ChoiceChipWidths = listOf(84.dp, 96.dp, 72.dp)
private val DaysLeftChipWidth = 40.dp
private val LabelWidth = 64.dp
private val AddButtonWidth = 108.dp
private val BubbleWidth = 128.dp
private val DoneTagWidth = 60.dp

// 완료 화면 의사 그림의 크기
private val PictureWidth = 148.dp
private val PictureHeight = 185.dp

private const val LARGE_FONT_SCALE = 2f
private val PreviewDoneHeight = 560.dp

@Composable
private fun VisitSkeletonsPreviewContent() {
    ItdamTheme {
        Column {
            Box(modifier = Modifier.background(ItdamTheme.colors.bgCanvas)) { VisitListSkeleton() }
            Column(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) {
                VisitSelectSkeleton()
                VisitScheduleSkeleton()
                MemoWritingSkeleton()
                MemoViewingSkeleton()
                VisitSummarySkeleton()
                VisitScheduleDoneSkeleton(modifier = Modifier.height(PreviewDoneHeight))
            }
        }
    }
}

@Preview
@Composable
private fun VisitSkeletonsPreview() {
    VisitSkeletonsPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun VisitSkeletonsLargeFontPreview() {
    VisitSkeletonsPreviewContent()
}
