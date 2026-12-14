package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlinx.coroutines.launch

private const val CLOSE_TEXT = "닫기"

private val HandleWidth = 40.dp
private val HandleHeight = 4.dp

/**
 * 아래에서 올라오는 시트 틀, 손잡이 · 시트 머리글(제목과 [닫기]) · 어두운 배경 표시
 * [닫기]나 바깥을 누르면 시트를 내린 뒤 [onDismiss]를 불러 닫고 아래 화면은 그대로 둠
 * 시트는 화면과 다른 창이라 화면의 토스트가 가려지므로, 시트에서 띄울 토스트는 [toastHostState]로 시트 내용 아래에 표시
 * 토스트는 내용 위에 겹치지 않아 맨 아래 버튼을 가리지 않고, 떠 있는 동안만 시트가 그만큼 길어짐 (2026-12-14 사용자 결정)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ItdamBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    toastHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // [닫기]도 바깥을 누를 때처럼 시트가 내려가는 움직임을 보인 뒤 닫음
    val closeSheet: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = ItdamTheme.radius.md, topEnd = ItdamTheme.radius.md),
        containerColor = ItdamTheme.colors.bgSurface,
        scrimColor = ScrimColor,
        dragHandle = { SheetHandle() },
    ) {
        Column {
            SheetBody(title = title, onClose = closeSheet, content = content)
            toastHostState?.let { ItdamToastHost(hostState = it) }
        }
    }
}

@Composable
private fun SheetHandle() {
    Box(
        modifier =
            Modifier
                .padding(top = ItdamTheme.spacing.md)
                .size(HandleWidth, HandleHeight)
                .background(ItdamTheme.colors.iconDefault, RoundedCornerShape(ItdamTheme.radius.full)),
    )
}

// 시트 안쪽 내용, Preview에서도 시트 창 없이 그려 보려고 따로 둠
@Composable
private fun SheetBody(
    title: String?,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            Modifier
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
                    .heightIn(min = MinTouchSize)
                    .clickable(role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = CLOSE_TEXT, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textPrimary)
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
