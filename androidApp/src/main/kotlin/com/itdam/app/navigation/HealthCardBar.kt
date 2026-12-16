package com.itdam.app.navigation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme

/** 02-02 추가 메뉴의 버튼 하나, 아이콘과 이름 */
internal class AddMenuItem(
    val text: String,
    @param:DrawableRes val iconRes: Int,
    val onClick: () -> Unit,
)

/**
 * 02-01 홈 아래 영역, 건강 카드 바와 바의 위 끝 가운데에 걸친 [+]
 * 02-02 추가 메뉴가 열린 동안 바를 어둡게 덮고 [+] 자리에 [×], 그 위에 [addMenuItems] 버튼을 나란히 띄움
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
    addMenuItems: List<AddMenuItem> = emptyList(),
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (isAddMenuOpen) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = MenuRowHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
            ) {
                addMenuItems.forEach { item ->
                    AddMenuButton(item = item, modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(ItdamTheme.spacing.lg))
        }
        // [+] · [×]의 가운데가 바의 위 끝에 오도록 바를 버튼 반만큼 내려 둠
        Box(contentAlignment = Alignment.TopCenter) {
            HealthCardBar(
                userName = userName,
                isDimmed = isAddMenuOpen,
                onOpen = onOpenHealthCard,
                modifier = Modifier.padding(top = AddButtonSize / 2),
            )
            when {
                isAddMenuOpen -> FabButton(description = CLOSE_DESCRIPTION, iconRotation = CLOSE_ICON_ROTATION, onClick = onCloseAddMenu)
                isAddButtonVisible -> FabButton(description = ADD_DESCRIPTION, iconRotation = 0f, onClick = onAddClick)
            }
        }
    }
}

/** 02-02 추가 메뉴의 흰 버튼, 위에 아이콘 · 아래에 이름 */
@Composable
private fun AddMenuButton(
    item: AddMenuItem,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    Column(
        modifier =
            modifier
                .background(ItdamTheme.colors.bgSurface, RoundedCornerShape(ItdamTheme.radius.xl))
                .clip(RoundedCornerShape(ItdamTheme.radius.xl))
                .clickable(role = Role.Button, onClick = item.onClick)
                .padding(start = spacing.lg, top = MenuButtonTopPadding, end = spacing.lg, bottom = MenuButtonBottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        // 두 아이콘의 크기가 달라도 이름 줄이 맞도록 같은 칸에 가운데 정렬
        Box(modifier = Modifier.size(MenuIconBoxSize), contentAlignment = Alignment.Center) {
            Image(painter = painterResource(item.iconRes), contentDescription = null)
        }
        Text(
            text = item.text,
            style = ItdamTheme.typography.medium14,
            color = ItdamTheme.colors.textBrand,
            textAlign = TextAlign.Center,
        )
    }
}

/** 파랑 그라데이션 동그라미 버튼, [+]는 02-02 추가 메뉴를 열고 더하기를 45도 돌린 [×]는 닫음 */
@Composable
private fun FabButton(
    description: String,
    iconRotation: Float,
    onClick: () -> Unit,
) {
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
            contentDescription = description,
            tint = ItdamTheme.colors.iconOnColor,
            modifier = Modifier.size(AddIconSize).rotate(iconRotation),
        )
    }
}

/**
 * 02-01 홈 아래에 고정된 건강 카드 바, 누르거나 위로 밀면 05-01 건강 카드 시트를 펼침
 * 02-02가 열린 동안 [isDimmed]로 어둡게 덮고, 누르면 메뉴만 닫힘
 * 왼쪽에 기본 정보의 이름, 이름을 불러오기 전이나 못 불러오면 이름 자리만 비움 (2026-12-17 사용자 결정)
 * 시스템 내비게이션 영역까지 바를 깔고 글은 그 위에 놓아 휴대폰의 제스처와 겹치지 않게 함
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HealthCardBar(
    userName: String?,
    isDimmed: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnOpen by rememberUpdatedState(onOpen)
    val spacing = ItdamTheme.spacing
    val shape = RoundedCornerShape(topStart = ItdamTheme.radius.xxl, topEnd = ItdamTheme.radius.xxl)
    val scrimColor = BottomSheetDefaults.ScrimColor

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(ItdamPalette.primary100, shape)
                .drawWithContent {
                    drawContent()
                    // 02-02가 열린 동안 바도 뒤 화면과 같이 어둡게 덮음
                    if (isDimmed) drawOutline(shape.createOutline(size, layoutDirection, this), scrimColor)
                }.clickable(role = Role.Button, onClick = onOpen)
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
private const val CLOSE_DESCRIPTION = "닫기"
private const val CLOSE_ICON_ROTATION = 45f
private const val PREVIEW_SCHEDULE_TEXT = "일정 등록"
private const val PREVIEW_MEDICATION_TEXT = "먹는 약 추가"
private const val PREVIEW_NAME = "홍길동"

// 바의 보이는 높이와 좌우 여백, High fi 값 (좌우 28은 간격 토큰 20 + 8)
private val BarVisibleHeight = 73.dp
private val BarHorizontalPadding = 28.dp

// [+]의 크기 · 그라데이션 · 그림자는 디자인 시스템에 없는 High fi 값 그대로 (2026-12-17 사용자 결정)
private val AddButtonSize = 51.dp

// 02-02 메뉴 버튼, High fi 값 (좌우 36은 간격 토큰 20 + 16, 위 32는 20 + 12, 아래 24는 20 + 4)
private val MenuRowHorizontalPadding = 36.dp
private val MenuButtonTopPadding = 32.dp
private val MenuButtonBottomPadding = 24.dp
private val MenuIconBoxSize = 28.dp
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
            addMenuItems =
                listOf(
                    AddMenuItem(PREVIEW_SCHEDULE_TEXT, R.drawable.ic_calendar_menu) {},
                    AddMenuItem(PREVIEW_MEDICATION_TEXT, R.drawable.ic_pill_menu) {},
                ),
        )
    }
}
