package com.itdam.app.feature.signup

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.component.showToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.SignupStage
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-01 로그인, 카카오 · Google 계정으로 시작하고 가입 단계에 맞는 화면으로 이동
 * [isLoginExpired]면 앱을 쓰는 중에 로그인이 풀려 온 것이라 토스트로 한 번 안내
 */
@Composable
internal fun LoginScreen(
    onLoggedIn: (SignupStage) -> Unit,
    modifier: Modifier = Modifier,
    isLoginExpired: Boolean = false,
    onLoginExpiredShown: () -> Unit = {},
    viewModel: LoginViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LoginEvent.LoggedIn -> onLoggedIn(event.stage)
                LoginEvent.LoginFailed -> scope.launch { toastHostState.showToast(LOGIN_FAILED_TOAST) }
                LoginEvent.NoConnection -> scope.launch { toastHostState.showToast(NO_CONNECTION_TOAST) }
            }
        }
    }

    LaunchedEffect(isLoginExpired) {
        if (!isLoginExpired) return@LaunchedEffect
        // 알린 것으로 바꾸면 이 효과가 멈추므로 토스트는 따로 띄움
        scope.launch { toastHostState.showToast(LOGIN_EXPIRED_TOAST) }
        onLoginExpiredShown()
    }

    LoginScreen(
        uiState = uiState,
        onLogin = viewModel::login,
        onOpenFullText = viewModel::openFullText,
        toastHostState = toastHostState,
        modifier = modifier,
    )

    uiState.openedTerm?.let { term -> TermsFullTextSheet(title = term.label, onDismiss = viewModel::closeFullText) }
}

@Composable
private fun LoginScreen(
    uiState: LoginUiState,
    onLogin: (LoginProvider) -> Unit,
    onOpenFullText: (ConsentTerm) -> Unit,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    // 배경은 상태 표시줄 뒤까지 채우고 내용만 안쪽 여백을 둠
    Scaffold(
        modifier = modifier.fillMaxSize().drawBehind { drawRect(loginBackgroundBrush(size.width, size.height)) },
        containerColor = Color.Transparent,
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        // 로고 묶음이 남는 높이의 가운데에 오되, 글자가 커서 넘치면 화면 전체를 스크롤
        BoxWithConstraints(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            LoginContent(
                uiState = uiState,
                onLogin = onLogin,
                onOpenFullText = onOpenFullText,
                modifier = Modifier.heightIn(min = maxHeight),
            )
        }
    }
}

@Composable
private fun LoginContent(
    uiState: LoginUiState,
    onLogin: (LoginProvider) -> Unit,
    onOpenFullText: (ConsentTerm) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.xl),
    ) {
        // 로고 묶음은 위아래 남는 높이를 나눠 가운데에 두고, 남는 높이가 없으면 줄지 않고 화면 전체가 스크롤됨
        Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            BrandBlock()
        }
        Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
            SocialLoginButton(
                text = KAKAO_BUTTON,
                iconRes = R.drawable.ic_kakao,
                containerColor = KakaoContainerColor,
                contentColor = KakaoLabelColor,
                enabled = !uiState.isLoggingIn,
                onClick = { onLogin(LoginProvider.KAKAO) },
            )
            SocialLoginButton(
                text = GOOGLE_BUTTON,
                iconRes = R.drawable.ic_google,
                containerColor = ItdamTheme.colors.bgSurface,
                contentColor = ItdamTheme.colors.textPrimary,
                enabled = !uiState.isLoggingIn,
                onClick = { onLogin(LoginProvider.GOOGLE) },
            )
        }
        TermsLinks(onOpenFullText = onOpenFullText, modifier = Modifier.padding(top = ItdamTheme.spacing.sm))
    }
}

/** 로고와 그 아래 문구, 로고는 화면 읽기의 제목으로 "잇담"이라 읽힘 */
@Composable
private fun BrandBlock() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_logo_itdam),
            contentDescription = LOGO_DESCRIPTION,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = SLOGAN,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textOnColor,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * 카카오 · Google 로그인 버튼, 바탕색과 로고는 각 사 로그인 버튼 가이드를 따름
 * 로그인 처리 중에는 모양을 바꾸지 않고 누르기만 막음
 */
@Composable
private fun SocialLoginButton(
    text: String,
    @DrawableRes iconRes: Int,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.sm)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchSize)
                .clip(shape)
                .background(containerColor, shape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(SocialIconSize))
        Text(text = text, style = ItdamTheme.typography.semiBold16, color = contentColor, textAlign = TextAlign.Center)
    }
}

/** 버튼 아래 약관 링크 두 개, 누르면 01-02와 같은 전문 시트를 엶 */
@Composable
private fun TermsLinks(
    onOpenFullText: (ConsentTerm) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TermsLink(text = TERMS_OF_SERVICE_LINK, onClick = { onOpenFullText(ConsentTerm.TERMS_OF_SERVICE) })
        Text(text = LINK_SEPARATOR, style = ItdamTheme.typography.medium12, color = ItdamTheme.colors.textOnColor)
        TermsLink(text = PRIVACY_POLICY_LINK, onClick = { onOpenFullText(ConsentTerm.PRIVACY_POLICY) })
    }
}

@Composable
private fun TermsLink(
    text: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .heightIn(min = MinTouchSize)
                .contentPressClickable(onClick = onClick, touchPadding = PaddingValues(horizontal = ItdamTheme.spacing.xs)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = ItdamTheme.typography.medium12, color = ItdamTheme.colors.textOnColor)
    }
}

/** 배경 그라데이션, 피그마 그라데이션의 시작 · 끝 좌표를 프레임 크기(402 × 874)에 대한 비율로 옮김 */
private fun loginBackgroundBrush(
    width: Float,
    height: Float,
): Brush =
    Brush.linearGradient(
        colors = listOf(LoginGradientStartColor, LoginGradientEndColor),
        start = Offset(width * GRADIENT_START_X, height * GRADIENT_START_Y),
        end = Offset(width * GRADIENT_END_X, height * GRADIENT_END_Y),
    )

// 로그인 화면에만 쓰는 High fi 색, 디자인 시스템 팔레트에 없어 그대로 씀
private val LoginGradientStartColor = Color(0xFF006AFF)
private val LoginGradientEndColor = Color(0xFF49B9FF)

// 카카오 로그인 버튼 가이드의 바탕색과 글자색(검정 85%)
private const val KAKAO_LABEL_ALPHA = 0.85f
private val KakaoContainerColor = Color(0xFFFEE500)
private val KakaoLabelColor = Color.Black.copy(alpha = KAKAO_LABEL_ALPHA)

// 피그마 좌표 (348.5, 0) → (-256.6, 379.2)를 402 × 874로 나눈 값
private const val GRADIENT_START_X = 0.867f
private const val GRADIENT_START_Y = 0f
private const val GRADIENT_END_X = -0.638f
private const val GRADIENT_END_Y = 0.434f

/** 버튼 안 카카오 · Google 로고 크기, High fi 18 */
private val SocialIconSize = 18.dp

private const val LOGO_DESCRIPTION = "잇담"
private const val SLOGAN = "모두의 진료를 잇다"
private const val KAKAO_BUTTON = "카카오로 계속하기"
private const val GOOGLE_BUTTON = "Google로 계속하기"
private const val TERMS_OF_SERVICE_LINK = "서비스 이용약관"
private const val PRIVACY_POLICY_LINK = "개인정보 처리방침"
private const val LINK_SEPARATOR = "·"
private const val LOGIN_FAILED_TOAST = "로그인하지 못했어요. 다시 시도해 주세요"

// 임시 - 문구 확정되면 교체, 화면정의서 01-01의 예시 문구
private const val NO_CONNECTION_TOAST = "인터넷 연결을 확인해 주세요"

// 임시 - 문구 확정되면 교체
private const val LOGIN_EXPIRED_TOAST = "로그인이 풀렸어요. 다시 로그인해 주세요"

private const val LARGE_FONT_SCALE = 2f

@Preview
@Composable
private fun LoginScreenPreview() {
    ItdamTheme {
        LoginScreen(uiState = LoginUiState(), onLogin = {}, onOpenFullText = {}, toastHostState = remember { SnackbarHostState() })
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun LoginScreenLargeFontPreview() {
    ItdamTheme {
        LoginScreen(uiState = LoginUiState(), onLogin = {}, onOpenFullText = {}, toastHostState = remember { SnackbarHostState() })
    }
}
