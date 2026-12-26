package com.itdam.app.feature.healthcard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Dp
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
 * 칩 여러 개를 줄바꿈하며 놓고, [COLLAPSED_LINES]줄을 넘으면 나머지를 감추고 "...더 보기" 표시
 * [onToggleExpanded]가 없으면 줄이지 않고 모두 보여 줌
 */
@Composable
internal fun HealthCardChips(
    texts: List<String>,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    onToggleExpanded: (() -> Unit)? = null,
) {
    var hasMoreLines by remember(texts) { mutableStateOf(false) }
    val showsAll = expanded || onToggleExpanded == null
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
        ChipLines(
            maxLines = if (showsAll) Int.MAX_VALUE else COLLAPSED_LINES,
            spacing = ItdamTheme.spacing.sm,
            onMeasured = { lineCount -> hasMoreLines = lineCount > COLLAPSED_LINES },
        ) {
            texts.forEach { HealthCardChip(text = it) }
        }
        if (hasMoreLines && onToggleExpanded != null) {
            Text(
                text = if (expanded) COLLAPSE else SHOW_MORE,
                style = ItdamTheme.typography.medium12,
                color = ItdamTheme.colors.textBrand,
                modifier =
                    Modifier
                        .contentPressClickable(onClick = onToggleExpanded, touchPadding = PaddingValues(vertical = ItdamTheme.spacing.xs)),
            )
        }
    }
}

/** 왼쪽부터 채우고 넘치면 다음 줄로 내리며 [maxLines]줄까지만 놓음, 전체 줄 수를 [onMeasured]로 알림 */
@Composable
private fun ChipLines(
    maxLines: Int,
    spacing: Dp,
    onMeasured: (lineCount: Int) -> Unit,
    content: @Composable () -> Unit,
) {
    Layout(content = content) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val lines = mutableListOf<MutableList<Placeable>>()
        var lineWidth = 0
        measurables.forEach { measurable ->
            val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            if (lines.isEmpty() || lineWidth + gap + placeable.width > constraints.maxWidth) {
                lines += mutableListOf(placeable)
                lineWidth = placeable.width
            } else {
                lines.last() += placeable
                lineWidth += gap + placeable.width
            }
        }
        onMeasured(lines.size)

        // 놓지 않은 칩은 화면 읽기에서도 빠짐
        val shownLines = lines.take(maxLines)
        val height = shownLines.sumOf { line -> line.maxOf { it.height } } + gap * (shownLines.size - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, height) {
            var y = 0
            shownLines.forEach { line ->
                var x = 0
                line.forEach { placeable ->
                    placeable.placeRelative(x, y)
                    x += placeable.width + gap
                }
                y += line.maxOf { it.height } + gap
            }
        }
    }
}

private const val COLLAPSED_LINES = 2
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
