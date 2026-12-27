package com.itdam.app.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlinx.coroutines.delay

/** 뼈대 조각의 색, 흰 바탕이 기본이고 [ItdamSkeleton]과 [SkeletonCard]가 바탕에 맞게 바꿈 */
private val LocalSkeletonColor = compositionLocalOf { OnWhiteColor }

/** 뼈대가 이미 나타났는지, 전체 뼈대에서 구역 뼈대로 바뀌어도 끊기지 않도록 두 뼈대가 함께 씀 */
@Stable
internal class SkeletonAppearance(
    isShown: Boolean,
) {
    var isShown by mutableStateOf(isShown)
}

/** [SkeletonAppearance]를 기억함, [isLoading]이 바뀌면 새로 만들어 다음 로딩은 다시 잠시 기다린 뒤에 나타남 */
@Composable
internal fun rememberSkeletonAppearance(isLoading: Boolean = true): SkeletonAppearance {
    // Preview는 첫 순간만 그리므로 기다리지 않고 바로 보여 줌
    val isPreview = LocalInspectionMode.current
    return remember(isLoading) { SkeletonAppearance(isShown = isPreview) }
}

/**
 * 불러오는 중에 내용 자리에 두는 화면 모양의 뼈대, [content]에 [SkeletonText] 같은 조각을 실제 배치대로 놓음
 * 금방 끝나는 로딩에서 번쩍이지 않도록 잠시 뒤에 서서히 나타나고, 자리는 처음부터 차지함
 * 화면보다 긴 내용은 아래를 자르고, 화면 읽기는 조각 대신 불러오는 중이라고 한 번만 읽음
 * [isOnTintedSurface]는 바탕이 흰색이 아닌 화면에서 참, 조각을 한 단계 진하게 그림
 * 앞에 보이던 뼈대를 이어받는 자리에서는 같은 [appearance]를 넘겨 기다리지 않고 바로 보여 줌
 */
@Composable
internal fun ItdamSkeleton(
    modifier: Modifier = Modifier,
    isOnTintedSurface: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    appearance: SkeletonAppearance = rememberSkeletonAppearance(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val isShown = appearance.isShown
    LaunchedEffect(appearance) {
        delay(APPEAR_DELAY_MS)
        appearance.isShown = true
    }
    val alpha by animateFloatAsState(targetValue = if (isShown) 1f else 0f, animationSpec = tween(FADE_IN_MS), label = FADE_LABEL)
    Box(
        modifier =
            modifier
                .clipToBounds()
                .clearAndSetSemantics {
                    if (isShown) {
                        contentDescription = LOADING_DESCRIPTION
                        liveRegion = LiveRegionMode.Polite
                    }
                }.graphicsLayer { this.alpha = alpha },
    ) {
        CompositionLocalProvider(LocalSkeletonColor provides skeletonColor(isOnTintedSurface)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(align = Alignment.Top, unbounded = true)
                        .then(if (isShown) Modifier.shimmer() else Modifier)
                        .padding(contentPadding),
                verticalArrangement = verticalArrangement,
                horizontalAlignment = horizontalAlignment,
                content = content,
            )
        }
    }
}

/** 뼈대 안의 카드 바탕, 모양과 여백은 쓰는 화면의 실제 카드에 맞춤, [isTinted]면 흰색 대신 화면 바탕색 카드 */
@Composable
internal fun SkeletonCard(
    shape: Shape,
    modifier: Modifier = Modifier,
    isTinted: Boolean = false,
    hasBorder: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(ItdamTheme.spacing.xl),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = ItdamTheme.colors
    val border = if (hasBorder) Modifier.border(BorderWidth, colors.borderDefault, shape) else Modifier
    CompositionLocalProvider(LocalSkeletonColor provides skeletonColor(isTinted)) {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .background(if (isTinted) colors.bgCanvas else colors.bgSurface, shape)
                    .then(border)
                    .padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }
}

/** 조각 하나, 크기는 [modifier]로 정함 */
@Composable
internal fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(ItdamTheme.radius.xs),
) {
    Box(modifier = modifier.background(LocalSkeletonColor.current, shape))
}

/** 글 한 줄 자리, 높이는 [style]의 줄 높이를 따라 글자 크기를 키우면 함께 커지고 너비는 [modifier]로 정함 */
@Composable
internal fun SkeletonText(
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.height(style.lineHeightDp()), contentAlignment = Alignment.CenterStart) {
        SkeletonBlock(modifier = Modifier.fillMaxWidth().height(style.fontSizeDp()))
    }
}

/** 여러 줄로 된 글 자리, 마지막 줄은 짧게 둠 */
@Composable
internal fun SkeletonParagraph(
    lineCount: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = ItdamTheme.typography.regular16,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
        repeat(lineCount) { index ->
            SkeletonText(style = style, modifier = Modifier.fillMaxWidth(if (index == lineCount - 1) LAST_LINE_WIDTH_FRACTION else 1f))
        }
    }
}

/** 화면 위쪽의 제목과 그 아래 안내 글 자리 */
@Composable
internal fun SkeletonHeader(
    modifier: Modifier = Modifier,
    hasGuide: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        SkeletonText(style = ItdamTheme.typography.semiBold20, modifier = Modifier.fillMaxWidth(HEADER_WIDTH_FRACTION))
        if (hasGuide) SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.fillMaxWidth(GUIDE_WIDTH_FRACTION))
    }
}

/** 이름표와 입력 칸 자리, 높이는 [ItdamTextField]와 같음 */
@Composable
internal fun SkeletonField(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.width(LabelWidth))
        SkeletonBlock(modifier = Modifier.fillMaxWidth().height(inputHeight()), shape = RoundedCornerShape(ItdamTheme.radius.sm))
    }
}

/** 누르는 칩 자리, [widths]만큼 놓고 넘치면 아랫줄로 내림, [ItdamChip]처럼 누르는 영역 안에 작게 보임 */
@Composable
internal fun SkeletonChips(
    widths: List<Dp>,
    modifier: Modifier = Modifier,
) {
    val chipHeight = skeletonBoxHeight(ItdamTheme.typography.medium14, verticalPadding = ItdamTheme.spacing.sm)
    SkeletonPills(widths = widths, height = chipHeight, minSlotHeight = MinTouchSize, modifier = modifier)
}

/** 누르지 않는 작은 표시 자리, 높이는 쓰는 화면의 표시에 맞춤 */
@Composable
internal fun SkeletonTags(
    widths: List<Dp>,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    SkeletonPills(widths = widths, height = height, minSlotHeight = height, modifier = modifier)
}

@Composable
private fun SkeletonPills(
    widths: List<Dp>,
    height: Dp,
    minSlotHeight: Dp,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        widths.forEach { width ->
            Box(modifier = Modifier.heightIn(min = minSlotHeight), contentAlignment = Alignment.Center) {
                SkeletonBlock(modifier = Modifier.width(width).height(height), shape = RoundedCornerShape(ItdamTheme.radius.full))
            }
        }
    }
}

/** 꽉 찬 버튼 자리 */
@Composable
internal fun SkeletonButton(modifier: Modifier = Modifier) {
    SkeletonBlock(modifier = modifier.fillMaxWidth().height(MinTouchSize), shape = RoundedCornerShape(ItdamTheme.radius.md))
}

private fun skeletonColor(isOnTintedSurface: Boolean): Color = if (isOnTintedSurface) OnTintedColor else OnWhiteColor

@Composable
private fun TextStyle.fontSizeDp(): Dp = with(LocalDensity.current) { fontSize.toDp() }

/** 디자인 시스템 글자 스타일의 줄 높이는 글자 크기에 대한 비율로 정해져 있음 */
@Composable
private fun TextStyle.lineHeightDp(): Dp = fontSizeDp() * lineHeight.value

/** 글자 한 줄이 든 칸의 높이, 글자 크기를 키우면 함께 커짐 */
@Composable
internal fun skeletonBoxHeight(
    style: TextStyle,
    verticalPadding: Dp,
): Dp = style.lineHeightDp() + verticalPadding * 2

/** [ItdamTextField]의 입력 칸 높이 */
@Composable
private fun inputHeight(): Dp =
    skeletonBoxHeight(style = ItdamTheme.typography.medium16, verticalPadding = ItdamTheme.spacing.md).coerceAtLeast(MinTouchSize)

// 흰 바탕은 bg/surface-subtle과 같은 gray200, 회색 · 파란 바탕에서는 묻히지 않게 한 단계 진한 gray300을 옅게 씀
private const val ON_TINTED_ALPHA = 0.5f
private val OnWhiteColor = ItdamPalette.gray200
private val OnTintedColor = ItdamPalette.gray300.copy(alpha = ON_TINTED_ALPHA)

/** 이보다 빨리 끝나는 로딩에서는 뼈대를 보여 주지 않음 */
private const val APPEAR_DELAY_MS = 200L
private const val FADE_IN_MS = 150
private const val FADE_LABEL = "skeletonFadeIn"

// 임시 - 화면 읽기 문구 확정되면 교체
private const val LOADING_DESCRIPTION = "불러오는 중이에요"

private const val LAST_LINE_WIDTH_FRACTION = 0.6f
private const val HEADER_WIDTH_FRACTION = 0.6f
private const val GUIDE_WIDTH_FRACTION = 0.8f
private val LabelWidth = 64.dp

private const val PREVIEW_LINE_COUNT = 3
private val PreviewChipWidths = listOf(56.dp, 72.dp, 64.dp)

@Composable
private fun SkeletonPreviewPieces() {
    SkeletonText(style = ItdamTheme.typography.semiBold20, modifier = Modifier.width(PreviewChipWidths.last() * 2))
    SkeletonParagraph(lineCount = PREVIEW_LINE_COUNT)
    SkeletonField()
    SkeletonChips(widths = PreviewChipWidths)
    SkeletonButton()
}

@ComponentPreviews
@Composable
private fun ItdamSkeletonPreview() {
    ComponentPreviewSurface {
        ItdamSkeleton(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) { SkeletonPreviewPieces() }
        SkeletonCard(
            shape = RoundedCornerShape(ItdamTheme.radius.xl),
            isTinted = true,
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        ) { SkeletonPreviewPieces() }
    }
}
