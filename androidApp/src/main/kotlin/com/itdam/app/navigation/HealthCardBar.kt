package com.itdam.app.navigation

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 02-01 홈 아래 영역, 건강 카드 바와 바의 위 끝 가운데에 걸친 [+]
 * 02-02 추가 메뉴가 열린 동안 [+]를 숨기고 바 위에 [addMenuButtons]와 [×]를 띄움
 */
@Composable
internal fun HomeBottomBar(
    userName: String?,
    isAddButtonVisible: Boolean,
    isAddMenuOpen: Boolean,
    onAddClick: () -> Unit,
    onCloseAddMenu: () -> Unit,
    onOpenHealthCard: () -> Unit,
    modifier: Modifier = Modifier,
    addMenuButtons: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // 임시 - 02-02 추가 메뉴 UI 커밋에서 교체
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
        }
        // [+]의 가운데가 바의 위 끝에 오도록 바를 버튼 반만큼 내려 둠
        Box(contentAlignment = Alignment.TopCenter) {
            HealthCardBar(
                userName = userName,
                onOpen = onOpenHealthCard,
                modifier = Modifier.padding(top = AddButtonSize / 2),
            )
            if (isAddButtonVisible && !isAddMenuOpen) AddButton(onClick = onAddClick)
        }
    }
}

/** 파랑 그라데이션 동그라미 [+], 02-02 추가 메뉴를 엶 */
@Composable
private fun AddButton(onClick: () -> Unit) {
    Box(
        modifier =
            Modifier
                .size(AddButtonSize)
                .dropShadow(
                    CircleShape,
                    Shadow(radius = AddButtonShadowBlur, color = AddButtonShadowColor, offset = DpOffset(x = 0.dp, y = AddButtonShadowY)),
                ).background(AddButtonGradient, CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_fab_add),
            contentDescription = ADD_DESCRIPTION,
            tint = ItdamTheme.colors.iconOnColor,
            modifier = Modifier.size(AddIconSize),
        )
    }
}

/**
 * 02-01 홈 아래에 고정된 건강 카드 바, 누르거나 위로 밀면 05-01 건강 카드 시트를 펼침
 * 왼쪽에 기본 정보의 이름, 이름을 불러오기 전이나 못 불러오면 이름 자리만 비움 (2026-12-17 사용자 결정)
 * 시스템 내비게이션 영역까지 바를 깔고 글은 그 위에 놓아 휴대폰의 제스처와 겹치지 않게 함
 */
@Composable
private fun HealthCardBar(
    userName: String?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnOpen by rememberUpdatedState(onOpen)
    val spacing = ItdamTheme.spacing
    val shape = RoundedCornerShape(topStart = ItdamTheme.radius.xxl, topEnd = ItdamTheme.radius.xxl)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(ItdamPalette.primary100, shape)
                .clickable(role = Role.Button, onClick = onOpen)
                .pointerInput(Unit) {
                    // 밀기 거리는 화면정의서에 없어 시스템의 드래그 시작 거리를 넘겨 위로 끝나면 펼침
                    var dragged = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragged = 0f },
                        onDragEnd = { if (dragged < 0f) currentOnOpen() },
                    ) { _, dragAmount -> dragged += dragAmount }
                }.navigationBarsPadding()
                .heightIn(min = BarVisibleHeight)
                .padding(start = BarHorizontalPadding, top = spacing.xl, end = BarHorizontalPadding, bottom = spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text =
                buildAnnotatedString {
                    if (userName != null) {
                        append(userName)
                        append(NAME_GAP)
                        withStyle(SpanStyle(fontSize = ItdamTheme.typography.regular14.fontSize, color = ItdamTheme.colors.textSecondary)) {
                            append(HONORIFIC)
                        }
                    }
                },
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = OPEN_TEXT,
            style = ItdamTheme.typography.regular16,
            color = ItdamTheme.colors.textSecondary,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
    }
}

private const val OPEN_TEXT = "건강카드 열기"
private const val HONORIFIC = "님"
private const val NAME_GAP = " "
private const val ADD_DESCRIPTION = "추가 메뉴"
private const val CLOSE_MENU_TEXT = "×"
private const val PREVIEW_MENU_BUTTON_TEXT = "일정 등록"
private const val PREVIEW_NAME = "홍길동"

// 바의 보이는 높이와 좌우 여백, High fi 값 (좌우 28은 간격 토큰 20 + 8)
private val BarVisibleHeight = 73.dp
private val BarHorizontalPadding = 28.dp

// [+]의 크기 · 그라데이션 · 그림자는 디자인 시스템에 없는 High fi 값 그대로 (2026-12-17 사용자 결정)
private val AddButtonSize = 51.dp
private val AddIconSize = 32.dp
private val AddButtonGradientColors = listOf(Color(0xFF006AFF), Color(0xFF009DFF))

// 위에서 아래로 내려가며 왼쪽으로 조금 기욺, 시작 · 끝의 가로 위치는 버튼 폭에 대한 비율
private const val GRADIENT_START_X = 0.5784f
private const val GRADIENT_END_X = 0.4216f
private val AddButtonGradient =
    object : ShaderBrush() {
        override fun createShader(size: Size): Shader =
            LinearGradientShader(
                from = Offset(size.width * GRADIENT_START_X, 0f),
                to = Offset(size.width * GRADIENT_END_X, size.height),
                colors = AddButtonGradientColors,
            )
    }
private val AddButtonShadowColor = Color(0xFF6043FF).copy(alpha = ADD_SHADOW_ALPHA)
private val AddButtonShadowBlur = 13.dp
private val AddButtonShadowY = 5.dp

private const val ADD_SHADOW_ALPHA = 0.22f
private const val LARGE_FONT_SCALE = 2f

@Preview
@Composable
private fun HomeBottomBarPreview() {
    ItdamTheme {
        HomeBottomBar(
            userName = PREVIEW_NAME,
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
private fun HomeBottomBarLargeFontPreview() {
    ItdamTheme {
        HomeBottomBar(
            userName = PREVIEW_NAME,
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
            userName = null,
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
