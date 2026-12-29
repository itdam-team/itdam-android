package com.itdam.app.feature.signup

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogContent
import com.itdam.app.platform.NotificationPermission
import com.itdam.app.platform.rememberNotificationPermissionRequest
import org.koin.compose.koinInject

/** 01-01에서 앱을 처음 켰을 때 한 번, 알림이 필요한 이유를 알린 뒤 휴대폰의 알림 권한 창을 띄움 */
@Composable
internal fun NotificationPermissionDialog(permission: NotificationPermission = koinInject()) {
    var isOpen by remember(permission) { mutableStateOf(permission.needsFirstRequest) }
    val request = rememberNotificationPermissionRequest(permission)
    if (!isOpen) return
    // 바깥을 누르거나 뒤로 가기로 닫아도 권한 창은 띄움
    val openRequest = {
        isOpen = false
        permission.markRequested()
        request()
    }
    ItdamDialog(onDismiss = openRequest, title = PERMISSION_REASON) { NextButton(onClick = openRequest) }
}

@Composable
private fun NextButton(onClick: () -> Unit) {
    ItdamButton(text = NEXT, onClick = onClick, modifier = Modifier.fillMaxWidth())
}

// 임시 - 문구 확정되면 교체, 화면정의서 01-01의 예시 문구
private const val PERMISSION_REASON = "약 먹을 시간과 진료 날에 알려드리려면 알림을 허용해 주세요"
private const val NEXT = "다음"

@ComponentPreviews
@Composable
private fun NotificationPermissionDialogPreview() {
    ComponentPreviewSurface {
        ItdamDialogContent(title = PERMISSION_REASON, message = null) { NextButton(onClick = {}) }
    }
}
