package com.itdam.app

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.di.initKoin
import com.itdam.app.di.appModule
import com.itdam.app.platform.CurrentActivityHolder
import com.itdam.app.platform.MemoryKakaoTokenManager
import com.itdam.app.platform.PushNotifier
import com.kakao.sdk.auth.TokenManagerProvider
import com.kakao.sdk.common.KakaoSdk
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext

/** 앱 시작 시 빌드 종류별 설정을 공통 계층에 넘기고 의존성 주입 시작 */
internal class ItdamApplication :
    Application(),
    SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()

        initKoin(
            config =
                AppConfig(
                    baseUrl = BuildConfig.BASE_URL,
                    useMock = BuildConfig.USE_MOCK,
                    // 네트워크 로그(URL·헤더만)는 debug 빌드 전용
                    enableNetworkLog = BuildConfig.DEBUG,
                ),
            extraModules = listOf(appModule),
        ) {
            androidContext(this@ItdamApplication)
        }

        // 첫 화면이 열리기 전에 등록해야 계정 인증 창을 띄울 화면을 알 수 있음
        registerActivityLifecycleCallbacks(get<CurrentActivityHolder>())

        get<PushNotifier>().createChannels()

        // 앱 키를 적지 않은 debug 앱은 카카오 로그인만 쓸 수 없음
        if (BuildConfig.KAKAO_NATIVE_APP_KEY.isNotEmpty()) {
            // SDK 로그에는 토큰이 담길 수 있어 debug 빌드에서도 끔
            KakaoSdk.init(context = this, appKey = BuildConfig.KAKAO_NATIVE_APP_KEY, loggingEnabled = false)
            TokenManagerProvider.instance.manager = MemoryKakaoTokenManager()
        }
    }

    /** 약 사진을 받는 도구, 먹는 약의 사진이 기기에 남지 않도록 파일로 저장하지 않고 앱이 켜져 있는 동안 메모리에만 둠 */
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context).diskCache(null).build()
}
