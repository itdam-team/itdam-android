package com.itdam.app.feature.signup

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.itdam.app.R

/** 01-01 로그인과 시작 화면이 함께 쓰는 파란 그라데이션 배경 */
internal fun Modifier.loginBackground(): Modifier = drawBehind { drawRect(loginBackgroundBrush(size.width, size.height)) }

/** 01-01 로그인과 시작 화면이 함께 쓰는 로고, 화면 읽기의 제목으로 "잇담"이라 읽힘 */
@Composable
internal fun LoginLogo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_logo_itdam),
        contentDescription = LOGO_DESCRIPTION,
        modifier = modifier.semantics { heading() },
    )
}

/** 배경 그라데이션, 피그마 그라데이션의 시작 · 끝 좌표를 프레임 크기(402 × 874)에 대한 비율로 옮김 */
private fun loginBackgroundBrush(
    width: Float,
    height: Float,
): Brush =
    Brush.linearGradient(
        colors = listOf(LoginGradientStartColor, LoginGradientEndColor),
        start = Offset(width * GRADIENT_START_X, height * GRADIENT_START_Y),
        end = Offset(width * GRADIENT_END_X, height * GRADIENT_END_Y),
    )

// 이 배경에만 쓰는 High fi 색, 디자인 시스템 팔레트에 없어 그대로 씀
private val LoginGradientStartColor = Color(0xFF006AFF)
private val LoginGradientEndColor = Color(0xFF49B9FF)

// 피그마 좌표 (348.5, 0) → (-256.6, 379.2)를 402 × 874로 나눈 값
private const val GRADIENT_START_X = 0.867f
private const val GRADIENT_START_Y = 0f
private const val GRADIENT_END_X = -0.638f
private const val GRADIENT_END_Y = 0.434f

private const val LOGO_DESCRIPTION = "잇담"
