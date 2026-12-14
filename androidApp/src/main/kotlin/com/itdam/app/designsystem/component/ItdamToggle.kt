package com.itdam.app.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme

private val TrackWidth = 44.dp
private val TrackHeight = 26.dp
private val ThumbSize = 22.dp
private val ThumbStartOffset = 0.dp
private const val THUMB_OFFSET_LABEL = "thumbOffset"

/** 켜기 · 끄기 토글, 켜짐은 bg/brand, 꺼짐은 bg/disabled 바탕에 흰 동그라미 표시 */
@Composable
internal fun ItdamToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ItdamTheme.colors
    val trackShape = RoundedCornerShape(ItdamTheme.radius.full)
    val thumbPadding = ItdamTheme.spacing.xxs
    val thumbOffset by animateDpAsState(
        // 동그라미가 움직이는 거리는 바탕 폭에서 바탕 높이(동그라미 + 위아래 여백)를 뺀 값
        targetValue = if (checked) TrackWidth - TrackHeight else ThumbStartOffset,
        label = THUMB_OFFSET_LABEL,
    )

    Box(
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .size(TrackWidth, TrackHeight)
                .clip(trackShape)
                .background(if (checked) colors.bgBrand else colors.bgDisabled, trackShape)
                .padding(thumbPadding),
    ) {
        Box(
            modifier =
                Modifier
                    .offset(x = thumbOffset)
                    .size(ThumbSize)
                    .background(colors.bgSurface, trackShape),
        )
    }
}

@ComponentPreviews
@Composable
private fun ItdamTogglePreview() {
    ComponentPreviewSurface {
        ItdamToggle(checked = true, onCheckedChange = {})
        ItdamToggle(checked = false, onCheckedChange = {})
    }
}
