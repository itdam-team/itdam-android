package com.itdam.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.navigation.ItdamNavHost
import com.itdam.app.navigation.SignupStageHolder
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val signupStageHolder: SignupStageHolder by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            ItdamTheme {
                ItdamNavHost(signupStageHolder = signupStageHolder)
            }
        }
    }
}
