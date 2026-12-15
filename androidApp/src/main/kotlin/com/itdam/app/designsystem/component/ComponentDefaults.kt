package com.itdam.app.designsystem.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// 공용 부품 값은 피그마 화면정의서 와이어프레임(실제의 1.5배) 값을 1.5로 나눠 가장 가까운 디자인 시스템 값에 맞춤
// 두 값의 가운데면 큰 쪽, 누르는 부품의 높이는 MinTouchSize 이상 (2026-12-13 사용자 결정)
// #27부터 High fi 모양을 옮긴 부품은 High fi 값을 1배로 읽고, 토큰에 없는 값은 가장 가까운 디자인 시스템 값에 맞춤 (2026-12-15 사용자 결정)
// 아이콘만 있는 작은 버튼(입력 칸 지우기, 기록 카드 연필)은 보이는 칸을 24dp로 두고,
// 누르는 영역은 Compose가 최소 48dp까지 넓혀 받는 동작에 맡김, 에뮬레이터에서 48dp 안을 누르면 눌리는 것 확인 (2026-12-16 사용자 결정)

/** 누르는 부품의 최소 높이 */
internal val MinTouchSize = 48.dp

/** 테두리 굵기, 와이어프레임 1.5를 1.5로 나눈 값 */
internal val BorderWidth = 1.dp

/** 시트 · 팝업 뒤 배경을 어둡게 하는 정도, 와이어프레임의 '배경 어둡게' 검정 40% */
internal const val SCRIM_ALPHA = 0.4f

/** 시트 · 팝업 뒤 어두운 배경색 */
internal val ScrimColor = Color.Black.copy(alpha = SCRIM_ALPHA)

/** 줄 안에서 남은 폭을 모두 차지하게 하는 weight 값 */
internal const val FILL_REMAINING_WEIGHT = 1f
