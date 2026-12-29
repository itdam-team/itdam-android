package com.itdam.app.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.itdam.app.MainActivity
import com.itdam.app.R
import com.itdam.app.data.remote.pushMessageOf
import com.itdam.app.domain.model.NotificationKind

/** 휴대폰 설정에서 따로 끄고 켤 수 있는 알림 채널, [id]는 서버가 푸시에 적어 보내는 이름과 같음 */
private enum class PushChannel(
    val id: String,
    val channelName: String,
) {
    MEDICATION("medication", "복약 알림"),
    VISIT("appointment", "진료 알림"),
}

/** 휴대폰의 알림 채널을 만들고, 앱을 보고 있는 동안 온 푸시를 알림으로 표시 */
internal class PushNotifier(
    private val context: Context,
) {
    /** 앱을 보고 있지 않을 때는 시스템이 채널을 찾아 표시하므로 푸시가 오기 전에 만들어 둠 */
    fun createChannels() {
        val channels =
            PushChannel.entries.map { NotificationChannel(it.id, it.channelName, NotificationManager.IMPORTANCE_HIGH) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(channels)
    }

    /** 앱을 보고 있지 않을 때 시스템이 띄우는 것과 같은 모양과 동작, 모르는 종류이면 표시하지 않음 */
    fun show(
        title: String,
        body: String,
        data: Map<String, String>,
    ) {
        val channel =
            when (pushMessageOf(data)?.kind ?: return) {
                NotificationKind.MEDICATION -> PushChannel.MEDICATION
                NotificationKind.VISIT -> PushChannel.VISIT
            }
        // 같은 푸시가 다시 오면 새로 쌓지 않고 바꿔 보여 줌
        val tag = data[NOTIFICATION_ID_KEY] ?: data.toString()
        val notification =
            NotificationCompat
                .Builder(context, channel.id)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.notification_accent))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(openIntent(tag, data))
                .setAutoCancel(true)
                .build()
        val isAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (isAllowed) NotificationManagerCompat.from(context).notify(tag, PUSH_NOTIFICATION_ID, notification)
    }

    /** 시스템이 띄운 알림처럼 앱을 열면서 푸시에 담긴 값을 넘김 */
    private fun openIntent(
        tag: String,
        data: Map<String, String>,
    ): PendingIntent {
        val intent =
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        data.forEach { (key, value) -> intent.putExtra(key, value) }
        // 알림마다 요청 번호가 달라야 앞 알림을 눌렀을 때 뒤 알림의 값으로 열리지 않음
        return PendingIntent.getActivity(
            context,
            tag.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val NOTIFICATION_ID_KEY = "notification_id"

        /** 알림은 태그로 가르므로 번호는 하나만 씀 */
        const val PUSH_NOTIFICATION_ID = 0
    }
}
