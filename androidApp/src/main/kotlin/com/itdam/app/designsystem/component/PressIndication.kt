package com.itdam.app.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.itdam.app.designsystem.theme.ItdamTheme

// 누르는 영역은 48dp로 넓게 두고 물결 효과는 보이는 모양 근처에만 그리는 Modifier 모음
// 바탕이 있는 버튼은 물결 효과 대신 바탕색을 바꾸는 pressColorClickable을 씀

/** 아이콘 버튼의 눌림 원 반지름, 지름 40은 Material3 아이콘 버튼과 같은 크기 */
private val IconPressRadius = 20.dp

private val IconPressIndication = ripple(bounded = false, radius = IconPressRadius)

/** 아이콘만 있는 버튼의 누르기, 눌림은 칸 크기와 상관없이 칸 가운데의 지름 40 원으로 표시 */
internal fun Modifier.iconPressClickable(
    onClick: () -> Unit,
    enabled: Boolean = true,
): Modifier =
    clickable(
        interactionSource = null,
        indication = IconPressIndication,
        enabled = enabled,
        role = Role.Button,
        onClick = onClick,
    )

/** 누르는 칸 안의 아이콘이나 체크박스에만 붙이는 눌림 원, 누르기는 [interactionSource]를 함께 쓰는 바깥 칸이 받음 */
internal fun Modifier.iconPressIndication(interactionSource: InteractionSource): Modifier =
    indication(interactionSource = interactionSource, indication = IconPressIndication)

/**
 * 바탕이 없는 글자 버튼 · 펼치는 줄의 누르기, 눌림은 내용을 감싼 둥근 네모 안에만 표시
 * 앞에 둔 크기가 누르는 영역이고 내용은 그 왼쪽 가운데에 옴, [touchPadding]은 눌림 밖에 두는 누르는 영역의 여백
 */
@Composable
internal fun Modifier.contentPressClickable(
    onClick: () -> Unit,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    touchPadding: PaddingValues = PaddingValues(),
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = Role.Button,
            onClick = onClick,
        ).padding(touchPadding)
        .contentPressIndication(interactionSource)
}

/** 체크박스 줄의 누르기, 줄 전체가 눌리고 눌림은 [interactionSource]를 넘긴 [iconPressIndication]을 붙인 체크박스에만 표시 */
internal fun Modifier.checkPressToggleable(
    value: Boolean,
    interactionSource: MutableInteractionSource,
    onValueChange: (Boolean) -> Unit,
    enabled: Boolean = true,
): Modifier =
    toggleable(
        value = value,
        interactionSource = interactionSource,
        indication = null,
        enabled = enabled,
        role = Role.Checkbox,
        onValueChange = onValueChange,
    )

/** 토글이 있는 설정 줄처럼 켜고 끄는 줄의 누르기, 눌림 모양과 [touchPadding]은 [contentPressClickable]과 같음 */
@Composable
internal fun Modifier.contentPressToggleable(
    value: Boolean,
    role: Role,
    onValueChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    touchPadding: PaddingValues = PaddingValues(),
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .toggleable(
            value = value,
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onValueChange = onValueChange,
        ).padding(touchPadding)
        .contentPressIndication(interactionSource)
}

@Composable
private fun Modifier.contentPressIndication(interactionSource: InteractionSource): Modifier =
    this
        .wrapContentSize(Alignment.CenterStart)
        .outset(ItdamTheme.spacing.xs)
        .clip(RoundedCornerShape(ItdamTheme.radius.sm))
        .indication(interactionSource = interactionSource, indication = ripple())
        .padding(ItdamTheme.spacing.xs)

/** 자리는 그대로 두고 그리는 크기만 사방으로 [size]만큼 넓힘, 눌림 여백 때문에 배치가 밀리지 않게 함 */
private fun Modifier.outset(size: Dp): Modifier =
    layout { measurable, constraints ->
        val outset = size.roundToPx()
        val placeable = measurable.measure(constraints.offset(horizontal = outset * 2, vertical = outset * 2))
        layout(placeable.width - outset * 2, placeable.height - outset * 2) {
            placeable.place(x = -outset, y = -outset)
        }
    }
