package com.itdam.app.navigation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.DragSheetState
import com.itdam.app.designsystem.component.ItdamFabButton
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlin.math.roundToInt

/** 02-02 추가 메뉴의 버튼 하나, 아이콘과 이름 */
internal class AddMenuItem(
    val text: String,
    @param:DrawableRes val iconRes: Int,
    val onClick: () -> Unit,
)

/** 건강 카드 바를 끄는 일 묶음, 거리와 속도는 아래쪽이 양수이고 [onBarMeasured]는 바의 높이를 알림 */
internal class HealthCardBarDrag(
    val onBarMeasured: (height: Float) -> Unit,
    val onDrag: (delta: Float) -> Unit,
    val onDragStopped: suspend (velocity: Float) -> Unit,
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
    healthCardDrag: HealthCardBarDrag,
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
                drag = healthCardDrag,
                modifier = Modifier.padding(top = AddButtonSize / 2),
            )
            when {
                isAddMenuOpen -> {
                    ItdamFabButton(
                        description = CLOSE_DESCRIPTION,
                        onClick = onCloseAddMenu,
                        size = AddButtonSize,
                        iconRotation = CLOSE_ICON_ROTATION,
                    )
                }

                isAddButtonVisible -> {
                    ItdamFabButton(description = ADD_DESCRIPTION, onClick = onAddClick, size = AddButtonSize)
                }
            }
        }
    }
}

/**
 * 건강 카드 시트가 올라오는 동안 시트의 위 끝에 걸쳐 함께 올라가며 흐려지는 [+], 시트가 내려오면 반대로 나타남
 * 시트보다 위에 그려야 가려지지 않아 [HomeBottomBar]의 [+]와 따로 두고, 누르거나 화면 읽기로 고를 수 없음
 */
@Composable
internal fun FadingAddButton(
    sheetState: DragSheetState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().clearAndSetSemantics {}, contentAlignment = Alignment.TopCenter) {
        ItdamFabButton(
            description = null,
            onClick = null,
            size = AddButtonSize,
            modifier =
                Modifier
                    .centerOnSheetTop(sheetState)
                    .graphicsLayer { alpha = 1f - (sheetState.progress / ADD_BUTTON_FADE_END).coerceAtMost(1f) }
                    // 흐려지는 동안 버튼 밖의 그림자가 잘리지 않도록 그리는 자리를 넓힘
                    .padding(AddButtonShadowSpace),
        )
    }
}

/** 버튼의 가운데가 시트의 위 끝에 오도록 둠 */
private fun Modifier.centerOnSheetTop(sheetState: DragSheetState): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(placeable.width, constraints.maxHeight) {
            placeable.place(x = 0, y = (constraints.maxHeight - sheetState.visibleHeight - placeable.height / 2f).roundToInt())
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

/**
 * 02-01 홈 아래에 고정된 건강 카드 바, 누르면 05-01 건강 카드 시트를 한 번에 펼치고 위로 끌면 시트가 손가락을 따라 올라옴
 * 02-02가 열린 동안 [isDimmed]로 어둡게 덮고, 누르면 메뉴만 닫힘
 * 왼쪽에 기본 정보의 이름, 이름을 불러오기 전이나 못 불러오면 이름 자리만 비움
 * 시스템 내비게이션 영역까지 바를 깔고 글은 그 위에 놓아 휴대폰의 제스처와 겹치지 않게 함
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HealthCardBar(
    userName: String?,
    isDimmed: Boolean,
    onOpen: () -> Unit,
    drag: HealthCardBarDrag,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    val shape = RoundedCornerShape(topStart = ItdamTheme.radius.xxl, topEnd = ItdamTheme.radius.xxl)
    val scrimColor = BottomSheetDefaults.ScrimColor

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(ItdamPalette.primary100, shape)
                .drawWithContent {
                    drawContent()
                    // 02-02가 열린 동안 바도 뒤 화면과 같이 어둡게 덮음
                    if (isDimmed) drawOutline(shape.createOutline(size, layoutDirection, this), scrimColor)
                }.clickable(role = Role.Button, onClick = onOpen)
                .draggable(
                    state = rememberDraggableState(drag.onDrag),
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity -> drag.onDragStopped(velocity) },
                ).onSizeChanged { drag.onBarMeasured(it.height.toFloat()) }
                .navigationBarsPadding()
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
private val PreviewBarDrag = HealthCardBarDrag(onBarMeasured = {}, onDrag = {}, onDragStopped = {})

// 바의 보이는 높이와 좌우 여백, High fi 값 (좌우 28은 간격 토큰 20 + 8)
private val BarVisibleHeight = 73.dp
private val BarHorizontalPadding = 28.dp

// [+]의 크기, 홈 High fi 값
private val AddButtonSize = 51.dp

// 시트가 올라오는 거리 가운데 [+]가 완전히 사라지는 지점, 접힘 0 · 펼침 1
private const val ADD_BUTTON_FADE_END = 0.25f

// [+]의 그림자가 번지는 거리(흐림 13 + 아래로 5)보다 넓은 여백
private val AddButtonShadowSpace = 24.dp

// 02-02 메뉴 버튼, High fi 값 (좌우 36은 간격 토큰 20 + 16, 위 32는 20 + 12, 아래 24는 20 + 4)
private val MenuRowHorizontalPadding = 36.dp
private val MenuButtonTopPadding = 32.dp
private val MenuButtonBottomPadding = 24.dp
private val MenuIconBoxSize = 28.dp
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
            healthCardDrag = PreviewBarDrag,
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
            healthCardDrag = PreviewBarDrag,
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
            healthCardDrag = PreviewBarDrag,
            addMenuItems =
                listOf(
                    AddMenuItem(PREVIEW_SCHEDULE_TEXT, R.drawable.ic_calendar_menu) {},
                    AddMenuItem(PREVIEW_MEDICATION_TEXT, R.drawable.ic_pill_menu) {},
                ),
        )
    }
}
