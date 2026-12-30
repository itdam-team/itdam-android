package com.itdam.app.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 디자인 시스템 간격, 피그마의 2xs는 이름이 숫자로 시작할 수 없어 xxs로 씀 */
@Immutable
internal data class ItdamSpacing(
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
)

internal val ItdamSpacingValues = ItdamSpacing()
