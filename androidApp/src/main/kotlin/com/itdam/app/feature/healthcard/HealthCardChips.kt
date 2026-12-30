package com.itdam.app.feature.healthcard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.theme.ItdamTheme

/** 건강 카드의 칩, 적은 내용은 테두리 칩이고 "없음" · "입력 안 함"은 [filled] 회색 칩 (High fi 건강 카드) */
@Composable
internal fun HealthCardChip(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.sm)
    Text(
        text = text,
        style = ItdamTheme.typography.medium12,
        color = colors.textTertiary,
        modifier =
            modifier
                .background(if (filled) colors.bgSurfaceSubtle else colors.bgSurface, shape)
                .then(if (filled) Modifier else Modifier.border(BorderWidth, colors.borderStrong, shape))
                // High fi 좌우 10을 md로, 높이 28에 맞춰 위아래를 xs로 둠
                .padding(horizontal = ItdamTheme.spacing.md, vertical = ItdamTheme.spacing.xs),
    )
}

/**
 * 칩 여러 개를 줄바꿈하며 놓고, 한 줄을 넘으면 한 줄만 남기고 그 끝에 "...더 보기" 표시, 펼치면 마지막 칩 뒤에 "접기" 표시
 * [onToggleExpanded]가 없으면 줄이지 않고 모두 보여 줌
 */
@Composable
internal fun HealthCardChips(
    texts: List<String>,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    onToggleExpanded: (() -> Unit)? = null,
) {
    val spacing = ItdamTheme.spacing.sm
    Layout(
        contents =
            listOf(
                { texts.forEach { HealthCardChip(text = it) } },
                { if (onToggleExpanded != null) ExpandToggle(expanded = expanded, onClick = onToggleExpanded) },
            ),
        modifier = modifier,
    ) { (chipMeasurables, toggleMeasurables), constraints ->
        val gap = spacing.roundToPx()
        val itemConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val chips = chipMeasurables.map { it.measure(itemConstraints) }
        val toggle = toggleMeasurables.firstOrNull()?.measure(itemConstraints)
        val arrangement =
            arrangeChips(
                chipWidths = chips.map { it.width },
                toggleWidth = toggle?.width,
                gap = gap,
                maxWidth = constraints.maxWidth,
                expanded = expanded,
            )
        // 놓지 않은 칩과 버튼은 화면 읽기에서도 빠짐
        val lines = arrangement.chipLines.map { line -> line.map { chips[it] } }.toMutableList()
        if (toggle != null) {
            when (arrangement.togglePlace) {
                TogglePlace.NONE -> Unit
                TogglePlace.LAST_LINE -> lines[lines.lastIndex] = lines.last() + toggle
                TogglePlace.NEW_LINE -> lines += listOf(toggle)
            }
        }
        val lineHeights = lines.map { line -> line.maxOf { it.height } }
        layout(constraints.maxWidth, lineHeights.sum() + gap * (lines.size - 1).coerceAtLeast(0)) {
            var y = 0
            lines.forEachIndexed { index, line ->
                var x = 0
                line.forEach { placeable ->
                    placeable.placeRelative(x, y + (lineHeights[index] - placeable.height) / 2)
                    x += placeable.width + gap
                }
                y += lineHeights[index] + gap
            }
        }
    }
}

/** 줄인 칩을 펼치고 접는 글자 버튼 */
@Composable
private fun ExpandToggle(
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = if (expanded) COLLAPSE else SHOW_MORE,
        style = ItdamTheme.typography.medium12,
        color = ItdamTheme.colors.textBrand,
        modifier = Modifier.contentPressClickable(onClick = onClick, touchPadding = PaddingValues(vertical = ItdamTheme.spacing.xs)),
    )
}

/** 펼치고 접는 버튼을 놓는 자리 */
internal enum class TogglePlace { NONE, LAST_LINE, NEW_LINE }

/** 줄마다 놓을 칩의 순번과 펼치고 접는 버튼의 자리 */
internal data class ChipArrangement(
    val chipLines: List<List<Int>>,
    val togglePlace: TogglePlace,
)

/**
 * 칩을 왼쪽부터 채우고 넘치면 다음 줄로 내림
 * [toggleWidth]가 있고 한 줄을 넘으면, 접힌 동안은 버튼이 들어갈 자리를 남기고 한 줄만 놓음
 * 칩 하나만으로도 버튼이 들어갈 자리가 없으면 버튼을 아랫줄로 내림
 */
internal fun arrangeChips(
    chipWidths: List<Int>,
    toggleWidth: Int?,
    gap: Int,
    maxWidth: Int,
    expanded: Boolean,
): ChipArrangement {
    val lines = mutableListOf<List<Int>>()

    fun widthOf(line: List<Int>): Int = line.sumOf { chipWidths[it] } + gap * (line.size - 1).coerceAtLeast(0)
    chipWidths.indices.forEach { index ->
        val extended = lines.lastOrNull().orEmpty() + index
        if (lines.isEmpty() || widthOf(extended) > maxWidth) lines += listOf(index) else lines[lines.lastIndex] = extended
    }
    if (toggleWidth == null || lines.size <= 1) return ChipArrangement(lines, TogglePlace.NONE)

    fun hasRoomForToggle(line: List<Int>): Boolean = widthOf(line) + gap + toggleWidth <= maxWidth
    val shownLines =
        if (expanded) {
            lines
        } else {
            var line = lines.first()
            while (line.size > 1 && !hasRoomForToggle(line)) line = line.dropLast(1)
            listOf(line)
        }
    return ChipArrangement(shownLines, if (hasRoomForToggle(shownLines.last())) TogglePlace.LAST_LINE else TogglePlace.NEW_LINE)
}

private const val SHOW_MORE = "...더 보기"
private const val COLLAPSE = "접기"

private val PreviewTexts = List(size = 9) { "가상약${it}정" }

@ComponentPreviews
@Composable
private fun HealthCardChipsPreview() {
    ComponentPreviewSurface {
        HealthCardChip(text = "입력 안 함", filled = true)
        HealthCardChips(texts = PreviewTexts, onToggleExpanded = {})
        HealthCardChips(texts = PreviewTexts, expanded = true, onToggleExpanded = {})
    }
}
