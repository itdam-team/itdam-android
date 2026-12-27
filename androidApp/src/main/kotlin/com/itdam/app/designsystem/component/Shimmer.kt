package com.itdam.app.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 안에 놓인 [ItdamLoadingPlaceholder]들 위로 흰빛이 왼쪽에서 오른쪽으로 지나가는 효과
 * 빛이 자리 표시마다 따로 움직이지 않도록 자리 표시를 묶은 바깥 틀에 한 번만 붙임
 * 휴대폰에서 애니메이션을 끄면 움직이지 않음
 */
@Composable
internal fun Modifier.shimmer(): Modifier {
    val progress =
        rememberInfiniteTransition(label = SHIMMER_LABEL).animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = SHIMMER_DURATION_MS, easing = LinearEasing)),
            label = SHIMMER_LABEL,
        )
    val light = ItdamTheme.colors.bgSurface.copy(alpha = SHIMMER_LIGHT_ALPHA)
    val lightColors = listOf(light.copy(alpha = 0f), light, light.copy(alpha = 0f))
    // 빈 곳은 비추지 않고 자리 표시 위에만 빛을 그리도록 따로 합성
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val lightWidth = size.width * SHIMMER_LIGHT_WIDTH_FRACTION
            val startX = (size.width + lightWidth) * progress.value - lightWidth
            drawRect(
                brush = Brush.linearGradient(lightColors, start = Offset(startX, 0f), end = Offset(startX + lightWidth, 0f)),
                blendMode = BlendMode.SrcAtop,
            )
        }
}

private const val SHIMMER_LABEL = "shimmer"

/** 빛이 한 번 지나가는 시간 */
private const val SHIMMER_DURATION_MS = 1_200
private const val SHIMMER_LIGHT_ALPHA = 0.7f

/** 전체 너비에서 빛이 차지하는 비율 */
private const val SHIMMER_LIGHT_WIDTH_FRACTION = 0.6f
