package com.itdam.app.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme

// High fi 공개 설정의 토글 49.92 × 25.42, 동그라미 19.97
internal val ToggleTrackWidth = 50.dp
internal val ToggleTrackHeight = 26.dp
private val ThumbSize = 20.dp
private val ThumbPadding = 3.dp
private val ThumbStartOffset = 0.dp
private const val THUMB_OFFSET_LABEL = "thumbOffset"
private const val ENABLED_ALPHA = 1f
private const val DISABLED_ALPHA = 0.4f

// High fi 켜짐 검정, 맞는 색 역할이 없어 가장 가까운 원색을 씀
private val CheckedTrackColor = ItdamPalette.gray900

/**
 * 켜기 · 끄기 토글, 켜짐은 검정, 꺼짐은 bg/disabled 바탕에 흰 동그라미 표시 (High fi 기준)
 * [onCheckedChange]가 없으면 모양만 그림, 줄 전체를 눌러 바꾸는 곳에서 씀
 */
@Composable
internal fun ItdamToggle(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = ItdamTheme.colors
    val trackShape = RoundedCornerShape(ItdamTheme.radius.full)
    val thumbOffset by animateDpAsState(
        // 동그라미가 움직이는 거리는 바탕 폭에서 바탕 높이(동그라미 + 위아래 여백)를 뺀 값
        targetValue = if (checked) ToggleTrackWidth - ToggleTrackHeight else ThumbStartOffset,
        label = THUMB_OFFSET_LABEL,
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier =
            modifier
                .then(
                    if (onCheckedChange == null) {
                        Modifier
                    } else {
                        Modifier
                            .minimumInteractiveComponentSize()
                            .toggleable(
                                value = checked,
                                interactionSource = interactionSource,
                                indication = null,
                                enabled = enabled,
                                role = Role.Switch,
                                onValueChange = onCheckedChange,
                            )
                    },
                ).alpha(if (enabled) ENABLED_ALPHA else DISABLED_ALPHA)
                .size(ToggleTrackWidth, ToggleTrackHeight)
                .clip(trackShape)
                // 눌림은 누르는 영역이 아니라 보이는 바탕 안에만 표시
                .indication(interactionSource = interactionSource, indication = ripple())
                .background(if (checked) CheckedTrackColor else colors.bgDisabled, trackShape)
                .padding(ThumbPadding),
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
        ItdamToggle(checked = true, onCheckedChange = {}, enabled = false)
    }
}
