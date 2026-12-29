package com.itdam.app.feature.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamSettingCard
import com.itdam.app.designsystem.theme.ItdamTheme

/** 휴대폰에서 이 앱의 알림이 켜져 있는지, 권한 창이나 휴대폰 설정에서 돌아오면 다시 확인 */
@Composable
internal fun rememberIsNotificationAllowed(): Boolean {
    val context = LocalContext.current
    var isAllowed by remember { mutableStateOf(context.areNotificationsAllowed()) }
    LifecycleResumeEffect(context) {
        isAllowed = context.areNotificationsAllowed()
        onPauseOrDispose {}
    }
    return isAllowed
}

/**
 * 03-02 · 04-05 · 06-03에서 휴대폰의 알림이 꺼져 있을 때의 안내와 [설정 열기]
 * High fi에 그림이 없어 06-03의 토글과 같은 카드 모양으로 둠
 */
@Composable
internal fun PhoneNotificationGuide(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    ItdamSettingCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = ItdamTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        ) {
            Text(text = GUIDE, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textPrimary)
            ItdamButton(text = OPEN_SETTINGS, onClick = context::openNotificationSettings, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun Context.areNotificationsAllowed(): Boolean = NotificationManagerCompat.from(this).areNotificationsEnabled()

private fun Context.openNotificationSettings() {
    startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
}

private const val GUIDE = "휴대폰 설정에서 알림을 켜야 받을 수 있어요"
private const val OPEN_SETTINGS = "설정 열기"

@ComponentPreviews
@Composable
private fun PhoneNotificationGuidePreview() {
    ComponentPreviewSurface { PhoneNotificationGuide() }
}
