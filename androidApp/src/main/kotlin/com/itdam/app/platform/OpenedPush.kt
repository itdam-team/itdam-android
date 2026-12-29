package com.itdam.app.platform

import android.content.Intent
import com.itdam.app.data.remote.PushMessage
import com.itdam.app.data.remote.pushMessageOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** 사용자가 누른 푸시를 화면 이동에 전달, 화면이 준비되기 전에 눌렀으면 마지막 하나를 들고 기다림 */
internal class OpenedPush {
    private val channel = Channel<PushMessage>(Channel.CONFLATED)

    val messages: Flow<PushMessage> = channel.receiveAsFlow()

    /** 푸시를 눌러 앱이 열렸는지 [intent]에서 확인, 최근 앱 목록에서 다시 열 때 따라온 앞의 값은 무시 */
    fun readFrom(intent: Intent) {
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val extras = intent.extras ?: return

        // 글자가 아닌 값도 섞여 있어 getString으로 읽으면 값마다 경고 로그가 남음
        @Suppress("DEPRECATION")
        val data = extras.keySet().mapNotNull { key -> (extras.get(key) as? String)?.let { key to it } }.toMap()
        pushMessageOf(data)?.let(channel::trySend)
    }
}
