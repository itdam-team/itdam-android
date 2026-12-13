// 임시 - 홈 화면 UI 이슈에서 High fi 초안 보고 모양 교체
package com.itdam.app.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 02-01 홈 아래 영역, 건강 카드 바와 그 가운데 위에 떠 있는 [+]
 * 02-02 추가 메뉴가 열린 동안 [+]가 [×]로 바뀌고 그 위에 [addMenuButtons]를 나란히 띄움, 버튼 위에 메뉴의 번호 · 이름 표시
 */
@Composable
internal fun HomeBottomBar(
    isAddButtonVisible: Boolean,
    isAddMenuOpen: Boolean,
    onAddClick: () -> Unit,
    onCloseAddMenu: () -> Unit,
    onOpenHealthCard: () -> Unit,
    modifier: Modifier = Modifier,
    addMenuButtons: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (isAddMenuOpen) {
            PlaceholderTitle(
                info = ScreenInfo.ADD_MENU,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PlaceholderPadding),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                content = addMenuButtons,
            )
            Button(onClick = onCloseAddMenu) {
                Text(CLOSE_MENU_TEXT)
            }
        } else if (isAddButtonVisible) {
            Button(onClick = onAddClick) {
                Text(ADD_TEXT)
            }
        }
        HealthCardBar(onOpen = onOpenHealthCard)
    }
}

/**
 * 02-01 홈 아래에 고정된 건강 카드 바, 누르거나 위로 밀면 05-01 건강 카드 시트를 펼침
 * 시스템 내비게이션 영역 위에 놓아 휴대폰의 제스처와 겹치지 않게 함
 */
@Composable
private fun HealthCardBar(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnOpen by rememberUpdatedState(onOpen)

    Surface(modifier = modifier, tonalElevation = BarElevation) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .heightIn(min = MinBarHeight)
                    .clickable(role = Role.Button, onClick = onOpen)
                    .pointerInput(Unit) {
                        // 밀기 거리는 화면정의서에 없어 시스템의 드래그 시작 거리를 넘겨 위로 끝나면 펼침
                        var dragged = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dragged = 0f },
                            onDragEnd = { if (dragged < 0f) currentOnOpen() },
                        ) { _, dragAmount -> dragged += dragAmount }
                    },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = OPEN_TEXT,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private const val OPEN_TEXT = "건강카드 열기"
private const val ADD_TEXT = "+"
private const val CLOSE_MENU_TEXT = "×"
private const val PREVIEW_MENU_BUTTON_TEXT = "일정 등록"

// 임시 - 홈 화면 디자인 나오면 교체, 이 이슈에서 지운 하단 바의 값을 옮김
private val BarElevation = 3.dp
private val MinBarHeight = 64.dp

private const val LARGE_FONT_SCALE = 2f

@Preview
@Composable
private fun HomeBottomBarPreview() {
    ItdamTheme {
        HomeBottomBar(
            isAddButtonVisible = true,
            isAddMenuOpen = false,
            onAddClick = {},
            onCloseAddMenu = {},
            onOpenHealthCard = {},
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun HomeBottomBarMenuOpenLargeFontPreview() {
    ItdamTheme {
        HomeBottomBar(
            isAddButtonVisible = true,
            isAddMenuOpen = true,
            onAddClick = {},
            onCloseAddMenu = {},
            onOpenHealthCard = {},
        ) {
            Button(onClick = {}) { Text(PREVIEW_MENU_BUTTON_TEXT) }
        }
    }
}
