package com.itdam.app.platform

import android.annotation.SuppressLint
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.core.app.ActivityCompat

/**
 * 휴대폰의 알림 권한 창을 띄우는 함수, 창이 닫히면 [onClosed]를 부름
 * 허용이나 거부를 고르면 [permission]에 남겨 다시 묻지 않고, 고르지 않고 닫으면 남기지 않음
 */
@SuppressLint("InlinedApi")
@Composable
internal fun rememberNotificationPermissionRequest(
    permission: NotificationPermission,
    onClosed: () -> Unit = {},
): () -> Unit {
    val activity = LocalActivity.current
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            // 거부를 골랐을 때만 다시 설명할 수 있다고 알려 주므로, 고르지 않고 닫은 것과 가를 수 있음
            val isDenied =
                activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, NotificationPermission.NAME)
            if (isGranted || isDenied) permission.markAnswered()
            onClosed()
        }
    return { launcher.launch(NotificationPermission.NAME) }
}
