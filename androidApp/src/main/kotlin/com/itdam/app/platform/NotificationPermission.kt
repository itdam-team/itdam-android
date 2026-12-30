package com.itdam.app.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/** 휴대폰의 알림 권한을 물을 차례인지 확인, 권한을 따로 묻지 않는 Android 12 이하에서는 묻지 않음 */
internal class NotificationPermission(
    private val context: Context,
) {
    private val preferences by lazy { context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE) }

    /** 앱을 처음 켠 것인지, 01-01에서 이유를 알리고 물을 때 */
    val needsFirstRequest: Boolean
        get() = canRequest && !preferences.getBoolean(REQUESTED_KEY, false)

    /** 권한 창을 보고도 허용이나 거부를 고르지 않았는지, 04-05에서 [받을게요]를 고를 때 */
    val needsAnswer: Boolean
        get() = canRequest && !preferences.getBoolean(ANSWERED_KEY, false)

    private val canRequest: Boolean
        get() =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, NAME) != PackageManager.PERMISSION_GRANTED

    fun markRequested() = preferences.edit { putBoolean(REQUESTED_KEY, true) }

    fun markAnswered() = preferences.edit { putBoolean(ANSWERED_KEY, true) }

    companion object {
        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        const val NAME = Manifest.permission.POST_NOTIFICATIONS

        private const val PREFERENCES_NAME = "notification_permission"
        private const val REQUESTED_KEY = "requested"
        private const val ANSWERED_KEY = "answered"
    }
}
