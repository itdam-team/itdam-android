package com.itdam.app.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 디자인 시스템 모서리 둥글기, 피그마의 2xl은 이름이 숫자로 시작할 수 없어 xxl로 씀
 * xl(24)은 피그마 변수에 없고 홈 High fi의 묶음 상자 · 추가 메뉴 버튼 값 (2026-12-17 사용자 결정)
 */
@Immutable
internal data class ItdamRadius(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val full: Dp = 999.dp,
)

internal val ItdamRadiusValues = ItdamRadius()

// Material3 기본 부품이 쓰는 모서리 칸에 디자인 시스템 값을 연결 (2026-12-13 사용자 결정)
// 피그마에 값 없음, 2026-12-13 사용자 결정: small은 xs(4), large는 md(12)를 씀
internal val ItdamShapes =
    Shapes(
        extraSmall = RoundedCornerShape(ItdamRadiusValues.xs),
        small = RoundedCornerShape(ItdamRadiusValues.xs),
        medium = RoundedCornerShape(ItdamRadiusValues.md),
        large = RoundedCornerShape(ItdamRadiusValues.md),
        extraLarge = RoundedCornerShape(ItdamRadiusValues.xxl),
    )
