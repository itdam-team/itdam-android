package com.itdam.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.navigation.ItdamNavHost
import com.itdam.app.platform.OpenedPush
import org.koin.android.ext.android.inject

// androidx.activity의 enableEdgeToEdge 기본값과 같은 값, 라이트 모드일 때의 지금 모양 유지
private const val STATUS_BAR_SCRIM = Color.TRANSPARENT
private val NAVIGATION_BAR_LIGHT_SCRIM = Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
private val NAVIGATION_BAR_DARK_SCRIM = Color.argb(0x80, 0x1B, 0x1B, 0x1B)

class MainActivity : ComponentActivity() {
    private val openedPush: OpenedPush by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        // 앱은 라이트 테마만 쓰므로 휴대폰이 다크 모드여도 시스템 바 아이콘을 어둡게 고정
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(STATUS_BAR_SCRIM, STATUS_BAR_SCRIM),
            navigationBarStyle = SystemBarStyle.light(NAVIGATION_BAR_LIGHT_SCRIM, NAVIGATION_BAR_DARK_SCRIM),
        )
        super.onCreate(savedInstanceState)

        // 화면을 돌리거나 되살릴 때는 이미 따라간 푸시이므로 다시 읽지 않음
        if (savedInstanceState == null) openedPush.readFrom(intent)

        setContent {
            ItdamTheme {
                ItdamNavHost()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openedPush.readFrom(intent)
    }
}
