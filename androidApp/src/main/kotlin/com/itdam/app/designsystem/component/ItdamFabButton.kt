package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 파랑 그라데이션 동그라미 [+] 버튼, 02-01 홈의 추가 메뉴와 03-01 진료 전체보기의 일정 추가에서 씀
 * 크기는 화면마다 High fi 값이 달라 [size]로 받고, 더하기를 45도 돌린 [×]는 [iconRotation]으로 그림
 * [onClick]이 없으면 모양만 그리고 누를 수 없음
 * 그라데이션 · 그림자는 디자인 시스템에 없는 High fi 값 그대로
 */
@Composable
internal fun ItdamFabButton(
    description: String?,
    onClick: (() -> Unit)?,
    size: Dp,
    modifier: Modifier = Modifier,
    iconRotation: Float = 0f,
) {
    Box(
        modifier =
            modifier
                .size(size)
                .dropShadow(
                    CircleShape,
                    Shadow(radius = ShadowBlur, color = ShadowColor, offset = DpOffset(x = 0.dp, y = ShadowY)),
                ).background(Gradient, CircleShape)
                .clip(CircleShape)
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_fab_add),
            contentDescription = description,
            tint = ItdamTheme.colors.iconOnColor,
            modifier = Modifier.size(IconSize).rotate(iconRotation),
        )
    }
}

/** 목록 화면의 오른쪽 아래에 두는 [+], Scaffold의 floatingActionButton 자리에 씀 */
@Composable
internal fun ItdamScreenFab(
    description: String,
    onClick: () -> Unit,
) {
    ItdamFabButton(
        description = description,
        onClick = onClick,
        size = FabSize,
        modifier = Modifier.padding(end = ScreenFabEndPadding, bottom = ScreenFabBottomPadding),
    )
}

/** [+]의 크기, High fi 64 */
internal val FabSize = 64.dp

// Scaffold가 두는 여백 16에 더해 High fi처럼 화면 오른쪽에서 28, 아래에서 50 떨어지게 함
private val ScreenFabEndPadding = 12.dp
private val ScreenFabBottomPadding = 10.dp

/** 목록의 맨 아래 내용이 [ItdamScreenFab]에 가리지 않도록 아래에 더 띄울 높이 */
internal val ScreenFabSpace = FabSize + ScreenFabBottomPadding

private val IconSize = 32.dp
private val GradientColors = listOf(Color(0xFF006AFF), Color(0xFF009DFF))

// 위에서 아래로 내려가며 왼쪽으로 조금 기욺, 시작 · 끝의 가로 위치는 버튼 폭에 대한 비율
private const val GRADIENT_START_X = 0.5784f
private const val GRADIENT_END_X = 0.4216f
private val Gradient =
    object : ShaderBrush() {
        override fun createShader(size: Size): Shader =
            LinearGradientShader(
                from = Offset(size.width * GRADIENT_START_X, 0f),
                to = Offset(size.width * GRADIENT_END_X, size.height),
                colors = GradientColors,
            )
    }
private const val SHADOW_ALPHA = 0.22f
private val ShadowColor = Color(0xFF6043FF).copy(alpha = SHADOW_ALPHA)
private val ShadowBlur = 13.dp
private val ShadowY = 5.dp

private const val PREVIEW_DESCRIPTION = "추가"
private val PreviewSmallSize = 51.dp
private val PreviewLargeSize = 64.dp
private const val PREVIEW_CLOSE_ROTATION = 45f

@ComponentPreviews
@Composable
private fun ItdamFabButtonPreview() {
    ComponentPreviewSurface {
        Row {
            ItdamFabButton(description = PREVIEW_DESCRIPTION, onClick = {}, size = PreviewSmallSize)
            ItdamFabButton(description = PREVIEW_DESCRIPTION, onClick = {}, size = PreviewLargeSize)
            ItdamFabButton(
                description = PREVIEW_DESCRIPTION,
                onClick = {},
                size = PreviewSmallSize,
                iconRotation = PREVIEW_CLOSE_ROTATION,
            )
        }
    }
}
