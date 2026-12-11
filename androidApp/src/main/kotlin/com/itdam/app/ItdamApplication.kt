package com.itdam.app

import android.app.Application
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.di.initKoin
import com.itdam.app.di.appModule
import org.koin.android.ext.koin.androidContext

/** 앱이 시작될 때 빌드 종류별 설정을 공통 계층에 넘기고 의존성 주입을 시작한다. */
internal class ItdamApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        initKoin(
            config = AppConfig(
                baseUrl = BuildConfig.BASE_URL,
                useMock = BuildConfig.USE_MOCK,
                // 네트워크 로그(URL·헤더만)는 debug 빌드에서만 켠다.
                enableNetworkLog = BuildConfig.DEBUG,
            ),
            extraModules = listOf(appModule),
        ) {
            androidContext(this@ItdamApplication)
        }
    }
}
