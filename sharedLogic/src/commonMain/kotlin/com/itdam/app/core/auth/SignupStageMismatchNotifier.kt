package com.itdam.app.core.auth

import com.itdam.app.domain.model.SignupStage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** 가입을 마치지 않아 서버가 요청을 거절했음을 앱에 알림 */
public class SignupStageMismatchNotifier {
    private val mutableEvents = MutableSharedFlow<SignupStage>(extraBufferCapacity = 1)

    /** 거절될 때마다 서버의 가입 단계를 전달, 듣는 곳이 없을 때 거절된 것은 전달하지 않음 */
    public val events: SharedFlow<SignupStage> = mutableEvents.asSharedFlow()

    internal fun notifyMismatch(stage: SignupStage) {
        mutableEvents.tryEmit(stage)
    }
}
