package com.itdam.app.platform

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.itdam.app.data.remote.PushMessage
import com.itdam.app.data.remote.pushMessageOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.compose.koinInject

/**
 * 사용자가 누른 푸시를 화면 이동에 전달, 여러 번 눌렀으면 마지막 하나만 전달
 * 화면을 돌리는 것처럼 이동하기 전에 화면이 새로 만들어져도 빠지지 않도록 [finish]를 부를 때까지 들고 있음
 */
internal class OpenedPush {
    private val mutableMessage = MutableStateFlow<PushMessage?>(null)
    val message: StateFlow<PushMessage?> = mutableMessage.asStateFlow()

    private var holdCount = 0

    /** 보고 있는 화면에 적던 내용이나 저장하는 중인 것이 있어 푸시를 따라가지 않을지 */
    val isHeld: Boolean
        get() = holdCount > 0

    /** 푸시를 눌러 앱이 열렸는지 [intent]에서 확인, 최근 앱 목록에서 다시 열 때 따라온 앞의 값은 무시 */
    fun readFrom(intent: Intent) {
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val extras = intent.extras ?: return

        // 글자가 아닌 값도 섞여 있어 getString으로 읽으면 값마다 경고 로그가 남음
        @Suppress("DEPRECATION")
        val data = extras.keySet().mapNotNull { key -> (extras.get(key) as? String)?.let { key to it } }.toMap()
        pushMessageOf(data)?.let(::open)
    }

    fun open(message: PushMessage) {
        mutableMessage.value = message
    }

    /** [message]를 따라갔거나 따라가지 않기로 한 뒤 비움, 그사이 다른 푸시를 눌렀으면 그대로 둠 */
    fun finish(message: PushMessage) {
        mutableMessage.compareAndSet(expect = message, update = null)
    }

    fun hold() {
        holdCount++
    }

    fun release() {
        holdCount--
    }
}

/** [isNeeded]인 동안 푸시를 눌러도 지금 화면에 머묾, 목록 화면의 입력 시트나 저장 중처럼 그때만 떠나면 안 되는 화면에 둠 */
@Composable
internal fun StayOnPush(
    isNeeded: Boolean,
    openedPush: OpenedPush = koinInject(),
) {
    if (!isNeeded) return
    DisposableEffect(openedPush) {
        openedPush.hold()
        onDispose(openedPush::release)
    }
}
