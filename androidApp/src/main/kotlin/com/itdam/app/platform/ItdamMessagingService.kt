package com.itdam.app.platform

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.koin.android.ext.android.inject

/** 앱을 보고 있는 동안 온 푸시와 바뀐 토큰을 받음, 앱을 보고 있지 않을 때 온 푸시는 시스템이 알림으로 표시 */
internal class ItdamMessagingService : FirebaseMessagingService() {
    private val pushNotifier: PushNotifier by inject()
    private val pushTokenRegistrar: PushTokenRegistrar by inject()

    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.notification ?: return
        pushNotifier.show(title = notification.title.orEmpty(), body = notification.body.orEmpty(), data = message.data)
    }

    // 토큰을 받는 방식은 PushTokenRegistrar와 같게 맞춤
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        pushTokenRegistrar.register()
    }
}
