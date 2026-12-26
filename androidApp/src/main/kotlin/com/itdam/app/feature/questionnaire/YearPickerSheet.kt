package com.itdam.app.feature.questionnaire

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.RecordPeriod
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 01-11 연도 고르기 시트, 연도 목록을 위아래로 밀어 가운데 연도를 [완료]로 넣음
 * 대략 시기 칩은 누르면 바로 넣고 닫음, ×나 바깥을 누르면 칸은 그대로
 * [title]은 시트를 연 시기 칸의 이름, 예: "진단 시기"
 * 처음 가운데 연도는 칸에 고른 연도, 없으면 올해
 */
@Composable
internal fun YearPickerSheet(
    title: String,
    years: List<Int>,
    selected: RecordPeriod?,
    onSelect: (RecordPeriod) -> Unit,
    onDismiss: () -> Unit,
) {
    ItdamBottomSheet(onDismiss = onDismiss, title = title) {
        YearPickerContent(years = years, selected = selected, onSelect = onSelect)
    }
}

// 시트 안쪽 내용, Preview에서도 시트 창 없이 그려 보려고 따로 둠
@Composable
private fun YearPickerContent(
    years: List<Int>,
    selected: RecordPeriod?,
    onSelect: (RecordPeriod) -> Unit,
) {
    val initialIndex =
        remember(years, selected) {
            (selected as? RecordPeriod.Year)?.let { years.indexOf(it.year) }?.takeIf { it >= 0 } ?: 0
        }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val centeredIndex by remember { derivedStateOf { listState.centeredItemIndex() ?: initialIndex } }

    // 글자가 커지면 시트보다 길어져 시트 안을 스크롤
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        YearWheel(years = years, listState = listState, centeredIndex = centeredIndex)
        ItdamButton(
            text = SELECT_DONE,
            onClick = { years.getOrNull(centeredIndex)?.let { onSelect(RecordPeriod.Year(it)) } },
            enabled = years.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        )
        ApproximatePeriods(onSelect = onSelect)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun YearWheel(
    years: List<Int>,
    listState: LazyListState,
    centeredIndex: Int,
) {
    // 큰 글자에서도 연도가 잘리지 않도록 줄 높이를 글자 배율만큼 늘림
    val rowHeight = MinTouchSize * LocalDensity.current.fontScale
    val scope = rememberCoroutineScope()
    LazyColumn(
        state = listState,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(rowHeight * VISIBLE_ROW_COUNT),
        contentPadding = PaddingValues(vertical = rowHeight * SIDE_ROW_COUNT),
        flingBehavior = rememberSnapFlingBehavior(lazyListState = listState, snapPosition = SnapPosition.Center),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xxs),
    ) {
        itemsIndexed(years) { index, year ->
            YearRow(
                year = year,
                selected = index == centeredIndex,
                height = rowHeight,
                // 누른 연도를 가운데로 옮겨 화면 읽기 사용자도 고를 수 있게 함
                onClick = { scope.launch { listState.animateScrollToItem(index) } },
            )
        }
    }
}

@Composable
private fun YearRow(
    year: Int,
    selected: Boolean,
    height: Dp,
    onClick: () -> Unit,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .background(if (selected) colors.bgCanvas else colors.bgSurface, shape)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = yearText(year),
            style = if (selected) ItdamTheme.typography.semiBold20 else ItdamTheme.typography.regular16,
            color = if (selected) colors.textPrimary else colors.textTertiary,
        )
    }
}

@Composable
private fun ApproximatePeriods(onSelect: (RecordPeriod) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        Text(text = APPROXIMATE_GUIDE, style = ItdamTheme.typography.semiBold14, color = ItdamTheme.colors.textPrimary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            ApproximatePeriodOptions.forEach { (period, label) ->
                ItdamChip(text = label, onClick = { onSelect(period) })
            }
        }
    }
}

// 줄의 가운데가 목록 가운데에 가장 가까운 연도, 아직 그려지지 않았으면 null
private fun LazyListState.centeredItemIndex(): Int? {
    val info = layoutInfo
    val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / CENTER_DIVISOR
    return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / CENTER_DIVISOR - viewportCenter) }?.index
}

/** 정확히 모르면 고르는 대략 시기, [기억이 안나요]는 "시기 모름"으로 저장 */
private val ApproximatePeriodOptions: List<Pair<RecordPeriod, String>> =
    listOf(
        RecordPeriod.WithinFiveYears to "최근 5년 안",
        RecordPeriod.FiveToTenYears to "5~10년 전",
        RecordPeriod.OverTenYears to "10년 지남",
        RecordPeriod.Unknown to "기억이 안나요",
    )

private const val SELECT_DONE = "완료"
private const val APPROXIMATE_GUIDE = "정확히 모르면 골라 주세요"

/** 한 번에 보이는 연도 줄 수와 가운데 줄 위아래의 줄 수, 그림 기준 */
private const val VISIBLE_ROW_COUNT = 5
private const val SIDE_ROW_COUNT = 2
private const val CENTER_DIVISOR = 2

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_CURRENT_YEAR = 2026
private const val PREVIEW_BIRTH_YEAR = 1960
private const val PREVIEW_SELECTED_YEAR = 2024
private val PreviewYears = (PREVIEW_CURRENT_YEAR downTo PREVIEW_BIRTH_YEAR).toList()

@Composable
private fun YearPickerPreviewContent() {
    ItdamTheme {
        Box(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) {
            YearPickerContent(years = PreviewYears, selected = RecordPeriod.Year(PREVIEW_SELECTED_YEAR), onSelect = {})
        }
    }
}

@Preview
@Composable
private fun YearPickerSheetPreview() {
    YearPickerPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun YearPickerSheetLargeFontPreview() {
    YearPickerPreviewContent()
}
