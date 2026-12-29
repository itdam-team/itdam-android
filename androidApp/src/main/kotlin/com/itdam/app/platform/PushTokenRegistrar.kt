package com.itdam.app.platform

import com.google.firebase.messaging.FirebaseMessaging
import com.itdam.app.domain.repository.PushTokenRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * 이 기기의 푸시 토큰을 받아 서버에 등록, 앱을 켤 때와 로그인한 직후, 토큰이 바뀔 때 부름
 * 등록하지 못해도 화면에 알리지 않고 다음에 앱을 켤 때 다시 등록
 *
 * @param isEnabled 서버를 쓰는 앱인지, 아니면 등록하지 않음
 * @param scope 화면을 떠나도 등록이 이어지도록 앱과 함께 끝나는 범위
 */
internal class PushTokenRegistrar(
    private val isEnabled: Boolean,
    private val pushTokenRepository: PushTokenRepository,
    private val scope: CoroutineScope,
) {
    private var registerJob: Job? = null

    fun register() {
        if (!isEnabled) return
        // 아직 보내지 않은 앞 토큰은 보내지 않도록 멈추고 지금 토큰을 다시 받음, 이미 보낸 요청과의 순서는 저장소가 지킴
        registerJob?.cancel()
        registerJob = scope.launch { currentPushToken()?.let { pushTokenRepository.registerPushToken(it) } }
    }
}

/**
 * Firebase 설정이 없거나 토큰을 받지 못하면 null
 * 새 방식(register)은 토큰 대신 설치 식별값을 주므로, 토큰을 받는 서버에 맞춰 앞의 방식을 씀
 */
@Suppress("DEPRECATION")
private suspend fun currentPushToken(): String? =
    runCatching { FirebaseMessaging.getInstance().token }.getOrNull()?.let { task ->
        suspendCancellableCoroutine { continuation ->
            task.addOnCompleteListener { continuation.resume(if (it.isSuccessful) it.result else null) }
        }
    }
