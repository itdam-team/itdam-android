package com.itdam.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.core.result.ApiResult
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.feature.signup.LoginLogo
import com.itdam.app.feature.signup.loginBackground
import org.koin.compose.koinInject

/**
 * 번호 없는 시작 화면, 가입 단계를 조회해 [onStageLoaded]로 넘기고 그동안 01-01과 같은 배경에 로고 표시
 * 조회에 실패하면 공통 규칙대로 "내용을 불러오지 못했어요"와 [다시 시도] 표시
 */
@Composable
internal fun StartScreen(
    onStageLoaded: (SignupStage) -> Unit,
    modifier: Modifier = Modifier,
    authRepository: AuthRepository = koinInject(),
) {
    var attempt by remember { mutableIntStateOf(0) }
    var isLoadFailed by remember { mutableStateOf(false) }

    LaunchedEffect(attempt) {
        isLoadFailed = false
        when (val result = authRepository.currentStage()) {
            is ApiResult.Success -> onStageLoaded(result.data)
            else -> isLoadFailed = true
        }
    }

    StartScreen(isLoadFailed = isLoadFailed, onRetry = { attempt++ }, modifier = modifier)
}

@Composable
private fun StartScreen(
    isLoadFailed: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = if (isLoadFailed) Modifier.background(ItdamTheme.colors.bgSurface) else Modifier.loginBackground()
    Box(modifier = modifier.fillMaxSize().then(background), contentAlignment = Alignment.Center) {
        if (isLoadFailed) ItdamLoadError(onRetry = onRetry) else LoginLogo()
    }
}

private const val LARGE_FONT_SCALE = 2f

@Preview
@Composable
private fun StartScreenLoadingPreview() {
    ItdamTheme {
        StartScreen(isLoadFailed = false, onRetry = {})
    }
}

@Preview
@Composable
private fun StartScreenLoadFailedPreview() {
    ItdamTheme {
        StartScreen(isLoadFailed = true, onRetry = {})
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun StartScreenLoadFailedLargeFontPreview() {
    ItdamTheme {
        StartScreen(isLoadFailed = true, onRetry = {})
    }
}
