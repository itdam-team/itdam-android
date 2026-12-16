package com.itdam.app.feature.signup

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.SignupStage
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/** 01-01 로그인, Google · 카카오 계정으로 시작하고 가입 단계에 맞는 화면으로 이동 */
@Composable
internal fun LoginScreen(
    onLoggedIn: (SignupStage) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LoginEvent.LoggedIn -> onLoggedIn(event.stage)
                LoginEvent.LoginFailed -> scope.launch { toastHostState.showSnackbar(LOGIN_FAILED_TOAST) }
                LoginEvent.NoConnection -> scope.launch { toastHostState.showSnackbar(NO_CONNECTION_TOAST) }
            }
        }
    }

    LoginScreen(
        uiState = uiState,
        onLogin = viewModel::login,
        toastHostState = toastHostState,
        modifier = modifier,
    )
}

@Composable
private fun LoginScreen(
    uiState: LoginUiState,
    onLogin: (LoginProvider) -> Unit,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        // 로고 상자가 남는 높이를 채우되, 글자가 커서 넘치면 화면 전체를 스크롤
        BoxWithConstraints(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            LoginContent(uiState = uiState, onLogin = onLogin, modifier = Modifier.heightIn(min = maxHeight))
        }
    }
}

@Composable
private fun LoginContent(
    uiState: LoginUiState,
    onLogin: (LoginProvider) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        Text(
            text = TITLE,
            style = ItdamTheme.typography.semiBold24,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        LogoPlaceholder(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
            Text(text = SLOGAN, style = ItdamTheme.typography.semiBold16, color = ItdamTheme.colors.textPrimary)
            Text(text = GUIDE, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
        }
        ItdamButton(
            text = GOOGLE_BUTTON,
            onClick = { onLogin(LoginProvider.GOOGLE) },
            type = ItdamButtonType.Secondary,
            enabled = !uiState.isLoggingIn,
            modifier = Modifier.fillMaxWidth(),
        )
        ItdamButton(
            text = KAKAO_BUTTON,
            onClick = { onLogin(LoginProvider.KAKAO) },
            type = ItdamButtonType.Secondary,
            enabled = !uiState.isLoggingIn,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(text = RETURNING_USER_GUIDE, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
    }
}

// 임시 - 로고 이미지 나오면 교체, 화면정의서 그림처럼 테두리 상자에 글자만 두고 남는 높이를 채움 (2026-12-14 사용자 결정)
@Composable
private fun LogoPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .border(BorderWidth, ItdamTheme.colors.borderStrong),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = LOGO_PLACEHOLDER, style = ItdamTheme.typography.regular16, color = ItdamTheme.colors.textPrimary)
    }
}

private const val TITLE = "로그인"
private const val LOGO_PLACEHOLDER = "잇담 로고"
private const val SLOGAN = "나의 건강 비서, 잇담"
private const val GUIDE = "사용할 계정으로 시작해 주세요."
private const val GOOGLE_BUTTON = "Google로 계속하기"
private const val KAKAO_BUTTON = "카카오로 계속하기"
private const val RETURNING_USER_GUIDE = "이미 가입했다면 같은 계정으로 로그인해\n기존 기록을 이어서 볼 수 있어요."
private const val LOGIN_FAILED_TOAST = "로그인하지 못했어요. 다시 시도해 주세요"

// 임시 - 문구 확정되면 교체, 화면정의서 01-01의 예시 문구 (문구 확인 필요)
private const val NO_CONNECTION_TOAST = "인터넷 연결을 확인해 주세요"

private const val LARGE_FONT_SCALE = 2f

@Preview
@Composable
private fun LoginScreenPreview() {
    ItdamTheme {
        LoginScreen(uiState = LoginUiState(), onLogin = {}, toastHostState = remember { SnackbarHostState() })
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun LoginScreenLargeFontPreview() {
    ItdamTheme {
        LoginScreen(uiState = LoginUiState(), onLogin = {}, toastHostState = remember { SnackbarHostState() })
    }
}
