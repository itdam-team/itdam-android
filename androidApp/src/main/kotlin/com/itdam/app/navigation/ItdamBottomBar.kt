package com.itdam.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 02-01 홈과 05-01 건강 카드 전용 하단 바, 순서는 홈 / [+] / 건강 카드이고 [+]는 탭이 아닌 버튼
 * 임시 - 글자만 사용, 아이콘과 모양은 공용 컴포넌트(#6)에서 피그마 초안 보고 교체
 */
@Composable
internal fun ItdamBottomBar(
    selectedTab: ScreenInfo,
    onHomeClick: () -> Unit,
    onAddClick: () -> Unit,
    onHealthCardClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, tonalElevation = BarElevation) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomTabItem(
                label = ScreenInfo.HOME.title,
                selected = selectedTab == ScreenInfo.HOME,
                onClick = onHomeClick,
            )
            Box(
                modifier = Modifier
                    .weight(ITEM_WEIGHT)
                    .heightIn(min = MinItemHeight),
                contentAlignment = Alignment.Center,
            ) {
                Button(onClick = onAddClick) {
                    Text(ADD_TEXT)
                }
            }
            BottomTabItem(
                label = ScreenInfo.HEALTH_CARD.title,
                selected = selectedTab == ScreenInfo.HEALTH_CARD,
                onClick = onHealthCardClick,
            )
        }
    }
}

@Composable
private fun RowScope.BottomTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(ITEM_WEIGHT)
            .heightIn(min = MinItemHeight)
            // 화면정의서 00: 선택된 탭을 다시 누르면 반응 없음
            .selectable(selected = selected, role = Role.Tab, onClick = { if (!selected) onClick() }),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val ADD_TEXT = "+"

// 홈 / [+] / 건강 카드가 하단 바 너비를 똑같이 나눠 가짐
private const val ITEM_WEIGHT = 1f
private val BarElevation = 3.dp
private val MinItemHeight = 64.dp

private const val LARGE_FONT_SCALE = 2f

@Preview
@Composable
private fun ItdamBottomBarPreview() {
    ItdamTheme {
        ItdamBottomBar(selectedTab = ScreenInfo.HOME, onHomeClick = {}, onAddClick = {}, onHealthCardClick = {})
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun ItdamBottomBarLargeFontPreview() {
    ItdamTheme {
        ItdamBottomBar(selectedTab = ScreenInfo.HEALTH_CARD, onHomeClick = {}, onAddClick = {}, onHealthCardClick = {})
    }
}
