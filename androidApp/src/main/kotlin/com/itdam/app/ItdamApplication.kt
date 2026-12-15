package com.itdam.app

import android.app.Application
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.di.initKoin
import com.itdam.app.data.fake.fakeDataModule
import com.itdam.app.di.appModule
import org.koin.android.ext.koin.androidContext

/** 앱 시작 시 빌드 종류별 설정을 공통 계층에 넘기고 의존성 주입 시작 */
internal class ItdamApplication : Application() {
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
            // 임시 - API 명세 확정되면 fakeDataModule을 실제 저장소 모듈로 교체
            extraModules = listOf(fakeDataModule, appModule),
        ) {
            androidContext(this@ItdamApplication)
        }
    }
}
