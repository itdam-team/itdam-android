package com.itdam.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                TemporaryEntryScreen()
            }
        }
    }
}

private const val LARGE_FONT_SCALE = 2f

/** 임시 — 화면 이동 뼈대가 들어오면 교체. 앱 이름만 보여 준다. */
@Composable
private fun TemporaryEntryScreen() {
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = stringResource(R.string.app_name))
        }
    }
}

@Preview
@Composable
private fun TemporaryEntryScreenPreview() {
    MaterialTheme {
        TemporaryEntryScreen()
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun TemporaryEntryScreenLargeFontPreview() {
    MaterialTheme {
        TemporaryEntryScreen()
    }
}
