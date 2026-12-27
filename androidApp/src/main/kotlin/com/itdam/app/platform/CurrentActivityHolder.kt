package com.itdam.app.platform

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference

/** 지금 보이는 Activity를 알려 줌, 계정 인증 창은 Activity 위에서만 열 수 있음 */
internal class CurrentActivityHolder : Application.ActivityLifecycleCallbacks {
    // 닫힌 화면을 붙잡아 두지 않도록 약한 참조로 보관
    private var activity = WeakReference<Activity>(null)

    val current: Activity?
        get() = activity.get()

    override fun onActivityResumed(activity: Activity) {
        this.activity = WeakReference(activity)
    }

    override fun onActivityDestroyed(activity: Activity) {
        if (current === activity) this.activity.clear()
    }

    override fun onActivityCreated(
        activity: Activity,
        savedInstanceState: Bundle?,
    ) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(
        activity: Activity,
        outState: Bundle,
    ) = Unit
}
