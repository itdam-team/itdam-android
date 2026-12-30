package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** × 닫기 버튼을 TalkBack이 읽는 이름, 화면정의서의 [닫기] */
private const val CLOSE_TEXT = "닫기"

// High fi 손잡이 68 × 6, 맞는 색 역할이 없어 원색 gray300을 씀
private val HandleWidth = 68.dp
private val HandleHeight = 6.dp
private val HandleColor = ItdamPalette.gray300

/** 닫기 × 아이콘 크기, High fi 24 */
private val CloseIconSize = 24.dp

/**
 * 아래에서 올라오는 시트 틀, 손잡이 · 시트 머리글(제목과 × 닫기 버튼) · 어두운 배경 표시 (High fi 기준)
 * × 닫기 버튼이나 바깥을 누르면 시트를 내린 뒤 [onDismiss]를 불러 닫고 아래 화면은 그대로 둠
 * 시트는 화면과 다른 창이라 화면의 토스트가 가려지므로, 시트에서 띄울 토스트는 [toastHostState]로 시트 내용 아래에 표시
 * 토스트는 내용 위에 겹치지 않아 맨 아래 버튼을 가리지 않고, 떠 있는 동안만 시트가 그만큼 길어짐
 * [dismissible]이 거짓인 동안은 × · 아래로 끌기 · 바깥 · 뒤로 가기로 닫히지 않고, ×는 모양 그대로 눌러도 반응 없음
 * [onBlockedDismiss]를 주면 그동안 × · 바깥 · 뒤로 가기를 눌렀을 때 불러, 닫아도 되는지 물을 수 있음 (끌기는 반응 없음)
 * [heightFraction]을 주면 시트 높이를 화면 높이의 그 비율로 고정, 주지 않으면 내용만큼 올라옴
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ItdamBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    toastHostState: SnackbarHostState? = null,
    dismissible: Boolean = true,
    onBlockedDismiss: (() -> Unit)? = null,
    heightFraction: Float? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val currentDismissible by rememberUpdatedState(dismissible)
    val currentOnBlockedDismiss by rememberUpdatedState(onBlockedDismiss)
    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            // 끌기를 막은 동안 숨기려는 변화는 바깥 누르기 · 뒤로 가기뿐이라 여기서 알림
            confirmValueChange = { value ->
                val isAllowed = value != SheetValue.Hidden || currentDismissible
                if (!isAllowed) currentOnBlockedDismiss?.invoke()
                isAllowed
            },
        )
    val scope = rememberCoroutineScope()
    // × 닫기 버튼도 바깥을 누를 때처럼 시트가 내려가는 움직임을 보인 뒤 닫음
    val closeSheet: () -> Unit = {
        if (dismissible) {
            scope.launch { sheetState.hide() }.invokeOnCompletion {
                if (!sheetState.isVisible) onDismiss()
            }
        } else {
            onBlockedDismiss?.invoke()
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (dismissible) onDismiss() else onBlockedDismiss?.invoke() },
        modifier = modifier,
        sheetState = sheetState,
        sheetGesturesEnabled = dismissible,
        properties =
            (dismissible || onBlockedDismiss != null).let { reactsToOutside ->
                ModalBottomSheetProperties(shouldDismissOnBackPress = reactsToOutside, shouldDismissOnClickOutside = reactsToOutside)
            },
        shape = RoundedCornerShape(topStart = ItdamTheme.radius.md, topEnd = ItdamTheme.radius.md),
        containerColor = ItdamTheme.colors.bgSurface,
        scrimColor = ScrimColor,
        dragHandle = { SheetHandle() },
    ) {
        Column(modifier = heightFraction?.let { Modifier.sheetHeight(it) } ?: Modifier) {
            SheetBody(
                title = title,
                onClose = closeSheet,
                modifier = if (heightFraction != null) Modifier.weight(FILL_REMAINING_WEIGHT) else Modifier,
                content = content,
            )
            toastHostState?.let { ItdamToastHost(hostState = it) }
        }
    }
}

// 손잡이를 뺀 자리에서 시트 위로 비워 둘 높이만큼 줄여, 손잡이까지 합친 시트가 화면의 [fraction]이 되게 함
@Composable
private fun Modifier.sheetHeight(fraction: Float): Modifier {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    return layout { measurable, constraints ->
        val height = (constraints.maxHeight - windowHeight * (1f - fraction)).roundToInt().coerceAtLeast(0)
        val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
}

@Composable
private fun SheetHandle() {
    Box(
        modifier =
            Modifier
                .padding(top = ItdamTheme.spacing.md)
                .size(HandleWidth, HandleHeight)
                .background(HandleColor, RoundedCornerShape(ItdamTheme.radius.full)),
    )
}

// 시트 안쪽 내용, Preview에서도 시트 창 없이 그려 보려고 따로 둠
@Composable
private fun SheetBody(
    title: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = ItdamTheme.spacing.xl, end = ItdamTheme.spacing.xl, bottom = ItdamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        SheetHeader(title = title, onClose = onClose)
        content()
    }
}

@Composable
private fun SheetHeader(
    title: String?,
    onClose: () -> Unit,
) {
    val closeInteractionSource = remember { MutableInteractionSource() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title.orEmpty(),
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
        )
        Box(
            modifier =
                Modifier
                    .size(MinTouchSize)
                    .clickable(
                        interactionSource = closeInteractionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClose,
                    ).semantics { contentDescription = CLOSE_TEXT },
            // 누르는 영역은 48dp로 두고 아이콘은 High fi처럼 시트 오른쪽 여백에 붙임
            contentAlignment = Alignment.CenterEnd,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close_bold),
                contentDescription = null,
                tint = ItdamTheme.colors.iconDefault,
                modifier = Modifier.iconPressIndication(closeInteractionSource).size(CloseIconSize),
            )
        }
    }
}

private const val PREVIEW_TITLE = "언제였나요?"
private const val PREVIEW_BUTTON = "선택 완료"

@ComponentPreviews
@Composable
private fun ItdamBottomSheetPreview() {
    ComponentPreviewSurface {
        Column(
            modifier =
                Modifier
                    .background(
                        ItdamTheme.colors.bgSurface,
                        RoundedCornerShape(topStart = ItdamTheme.radius.md, topEnd = ItdamTheme.radius.md),
                    ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SheetHandle()
            SheetBody(title = PREVIEW_TITLE, onClose = {}) {
                ItdamButton(text = PREVIEW_BUTTON, onClick = {}, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
