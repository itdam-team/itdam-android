package com.itdam.app.feature.visit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 입력 칸 두 개를 반씩 나란히 두고, 글자가 커져 값이 칸 안에 한 줄로 들어가지 않으면 위아래로 놓음
 * 값을 적는 동안 배치가 바뀌지 않도록 지금 값이 아니라 칸에 들어갈 가장 긴 글자 [widestTexts]로 정함
 *
 * @param extraWidth 칸에서 글자 말고 차지하는 폭, 안쪽 여백과 아이콘 등
 */
@Composable
internal fun PairedFields(
    widestTexts: List<String>,
    extraWidth: Dp,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    val gap = ItdamTheme.spacing.md
    val style = ItdamTheme.typography.medium16
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val textWidth =
        remember(widestTexts, style, density) {
            with(density) { widestTexts.maxOf { textMeasurer.measure(it, style).size.width }.toDp() }
        }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (textWidth + extraWidth <= (maxWidth - gap) / 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                first(Modifier.weight(FILL_REMAINING_WEIGHT))
                second(Modifier.weight(FILL_REMAINING_WEIGHT))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        }
    }
}
