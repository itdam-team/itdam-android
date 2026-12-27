package com.itdam.app.feature.questionnaire

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.SkeletonCard
import com.itdam.app.designsystem.component.SkeletonChips
import com.itdam.app.designsystem.component.SkeletonHeader
import com.itdam.app.designsystem.component.SkeletonParagraph
import com.itdam.app.designsystem.component.SkeletonTags
import com.itdam.app.designsystem.component.SkeletonText
import com.itdam.app.designsystem.component.skeletonBoxHeight
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.QuestionnaireItem

/** 01-04 문진 체크리스트를 불러오는 동안 두는 뼈대, 제목 · 안내와 항목 네 줄이 든 카드 */
@Composable
internal fun ChecklistSkeleton(modifier: Modifier = Modifier) {
    val spacing = ItdamTheme.spacing
    ItdamSkeleton(modifier = modifier, contentPadding = PaddingValues(spacing.xl)) {
        SkeletonHeader(hasGuide = false)
        Spacer(modifier = Modifier.height(spacing.sm))
        SkeletonParagraph(lineCount = GUIDE_LINE_COUNT, style = ItdamTheme.typography.medium14)
        Spacer(modifier = Modifier.height(spacing.xl + spacing.md))
        SkeletonCard(
            shape = RoundedCornerShape(ItdamTheme.radius.md),
            hasBorder = true,
            contentPadding = PaddingValues(horizontal = spacing.lg),
        ) {
            repeat(QuestionnaireItem.entries.size) { index ->
                if (index > 0) HorizontalDivider(thickness = BorderWidth, color = DividerColor)
                TaggedItemSkeleton(modifier = Modifier.padding(vertical = spacing.lg))
            }
        }
    }
}

/** 01-05 · 01-07 ~ 01-12 문진 항목을 불러오는 동안 두는 뼈대, 질문과 [있어요] · [없어요], 질문 아래에 안내 글이 있는 항목은 [hasGuide]가 참 */
@Composable
internal fun QuestionSkeleton(
    modifier: Modifier = Modifier,
    hasGuide: Boolean = false,
) {
    val spacing = ItdamTheme.spacing
    ItdamSkeleton(modifier = modifier, contentPadding = PaddingValues(spacing.xl)) {
        SkeletonHeader(hasGuide = false)
        if (hasGuide) {
            Spacer(modifier = Modifier.height(spacing.xl + spacing.md))
            SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.fillMaxWidth(GUIDE_WIDTH_FRACTION))
            Spacer(modifier = Modifier.height(spacing.md))
        } else {
            Spacer(modifier = Modifier.height(spacing.xl))
        }
        SkeletonChips(widths = PresenceChipWidths)
    }
}

/** 01-06 병별 기록을 불러오는 동안 두는 뼈대, 질문과 병마다 카드 */
@Composable
internal fun DiseaseRecordSkeleton(modifier: Modifier = Modifier) {
    ItdamSkeleton(
        modifier = modifier,
        contentPadding = PaddingValues(ItdamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
    ) {
        SkeletonHeader(hasGuide = false)
        repeat(DISEASE_CARD_COUNT) {
            SkeletonCard(
                shape = RoundedCornerShape(ItdamTheme.radius.md),
                hasBorder = true,
                contentPadding = PaddingValues(ItdamTheme.spacing.lg),
            ) { TaggedItemSkeleton() }
        }
    }
}

/** 이름과 그 아래 상태 표시 자리 */
@Composable
private fun TaggedItemSkeleton(modifier: Modifier = Modifier) {
    val typography = ItdamTheme.typography
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        SkeletonText(style = typography.medium16, modifier = Modifier.fillMaxWidth(ITEM_NAME_WIDTH_FRACTION))
        SkeletonTags(widths = listOf(TagWidth), height = skeletonBoxHeight(typography.medium10, verticalPadding = ItdamTheme.spacing.xxs))
    }
}

private const val GUIDE_LINE_COUNT = 2
private const val DISEASE_CARD_COUNT = 2
private const val GUIDE_WIDTH_FRACTION = 0.7f
private const val ITEM_NAME_WIDTH_FRACTION = 0.45f
private val TagWidth = 56.dp
private val PresenceChipWidths = listOf(72.dp, 72.dp)

// 체크리스트 카드의 구분선과 같은 원색
private val DividerColor = ItdamPalette.gray200

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun QuestionnaireSkeletonsPreviewContent() {
    ItdamTheme {
        Column(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) {
            ChecklistSkeleton()
            QuestionSkeleton()
            QuestionSkeleton(hasGuide = true)
            DiseaseRecordSkeleton()
        }
    }
}

@Preview
@Composable
private fun QuestionnaireSkeletonsPreview() {
    QuestionnaireSkeletonsPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun QuestionnaireSkeletonsLargeFontPreview() {
    QuestionnaireSkeletonsPreviewContent()
}
