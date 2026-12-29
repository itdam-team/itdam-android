package com.itdam.app.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 누르는 [ItdamChip]을 나란히 두고 폭이 모자라면 다음 줄로 넘기는 묶음
 * 칩마다 누르는 영역이 보이는 모양보다 위아래로 넓어, 그만큼을 줄 사이에서 빼 보이는 간격이 벌어지지 않게 함
 */
@Composable
internal fun ItdamChipFlow(
    modifier: Modifier = Modifier,
    maxItemsInEachRow: Int = Int.MAX_VALUE,
    chips: @Composable () -> Unit,
) {
    FlowRow(
        modifier = modifier,
        maxItemsInEachRow = maxItemsInEachRow,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(chipLineSpacing()),
    ) { chips() }
}

/** 칩 줄 사이에 더할 간격, 글자가 커져 칩이 누르는 영역만큼 높아지면 sm을 모두 둠 */
@Composable
internal fun chipLineSpacing(): Dp = (ItdamTheme.spacing.sm - chipHiddenSpace()).coerceAtLeast(0.dp)

/** 이름표와 그 아래 칩 사이에 더할 간격, 칩 위쪽의 보이지 않는 누르는 영역만 뺌 */
@Composable
internal fun chipLabelSpacing(): Dp = (ItdamTheme.spacing.sm - chipHiddenSpace() / 2).coerceAtLeast(0.dp)

/** 칩의 누르는 영역에서 보이는 모양을 뺀 위아래 높이의 합 */
@Composable
private fun chipHiddenSpace(): Dp {
    val chipHeight = skeletonBoxHeight(style = ItdamTheme.typography.medium14, verticalPadding = ItdamTheme.spacing.sm)
    return (MinTouchSize - chipHeight).coerceAtLeast(0.dp)
}

private val previewChips = listOf("고혈압", "당뇨병", "이상지질혈증", "심부전", "심근경색", "부정맥", "천식", "+")

@ComponentPreviews
@Composable
private fun ItdamChipFlowPreview() {
    ComponentPreviewSurface {
        ItdamChipFlow { previewChips.forEach { chip -> ItdamChip(text = chip, selected = chip == previewChips.first(), onClick = {}) } }
    }
}
