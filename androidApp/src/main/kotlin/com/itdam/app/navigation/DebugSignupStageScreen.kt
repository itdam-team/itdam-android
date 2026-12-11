package com.itdam.app.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme

/** debug 빌드에서만 값이 들어간다. 임시 화면 맨 아래의 debug 버튼이 이 값으로 가입 단계 화면을 연다. */
internal val LocalOpenDebugSignupStage = compositionLocalOf<(() -> Unit)?> { null }

/**
 * debug 빌드 전용 가입 단계 바꾸기 화면. 단계를 고르면 시작 화면부터 다시 시작해 첫 화면 분기를 확인한다.
 * 화면정의서에 없는 화면이라 번호가 없다.
 */
@Composable
internal fun DebugSignupStageScreen(
    currentStage: SignupStage,
    onStageSelected: (SignupStage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(BodyPadding),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing),
        ) {
            Text(text = DEBUG_TITLE, style = MaterialTheme.typography.titleLarge)
            Text(text = DEBUG_DESCRIPTION, style = MaterialTheme.typography.bodyMedium)
            Text(text = CURRENT_PREFIX + stageLabels.getValue(currentStage), style = MaterialTheme.typography.bodyMedium)
            SignupStage.entries.forEach { stage ->
                val target = stageTargets.getValue(stage)
                OutlinedButton(onClick = { onStageSelected(stage) }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stageLabels.getValue(stage) + ARROW_SEPARATOR + target.number + NUMBER_TITLE_SEPARATOR +
                            target.title,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** 임시 화면 맨 아래에 두는 debug 버튼. debug 빌드가 아니면 아무것도 그리지 않는다. */
@Composable
internal fun DebugSignupStageButton(modifier: Modifier = Modifier) {
    val openDebugSignupStage = LocalOpenDebugSignupStage.current ?: return
    OutlinedButton(onClick = openDebugSignupStage, modifier = modifier.fillMaxWidth()) {
        Text(text = DEBUG_BUTTON_TEXT, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

private val stageLabels = mapOf(
    SignupStage.NOT_LOGGED_IN to "로그인 전",
    SignupStage.CONSENT_PENDING to "동의 전",
    SignupStage.BASIC_INFO_PENDING to "기본 정보 전",
    SignupStage.COMPLETED to "가입 완료",
)

// resolveStartRoute가 고르는 첫 화면과 같아야 한다. 버튼 글자에 갈 곳을 보여 주려고 둔다.
private val stageTargets = mapOf(
    SignupStage.NOT_LOGGED_IN to ScreenInfo.LOGIN,
    SignupStage.CONSENT_PENDING to ScreenInfo.SERVICE_CONSENT,
    SignupStage.BASIC_INFO_PENDING to ScreenInfo.BASIC_INFO_INPUT,
    SignupStage.COMPLETED to ScreenInfo.HOME,
)

private const val DEBUG_TITLE = "DEBUG · 가입 단계 바꾸기"
private const val DEBUG_BUTTON_TEXT = "DEBUG · 가입 단계 바꾸기"
private const val DEBUG_DESCRIPTION = "단계를 고르면 시작 화면부터 다시 시작해요."
private const val CURRENT_PREFIX = "지금: "
private const val ARROW_SEPARATOR = " → "
private const val NUMBER_TITLE_SEPARATOR = " "
private val BodyPadding = 24.dp
private val ItemSpacing = 8.dp

private const val LARGE_FONT_SCALE = 2f

@Preview
@Composable
private fun DebugSignupStageScreenPreview() {
    ItdamTheme {
        DebugSignupStageScreen(currentStage = SignupStage.NOT_LOGGED_IN, onStageSelected = {})
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun DebugSignupStageScreenLargeFontPreview() {
    ItdamTheme {
        DebugSignupStageScreen(currentStage = SignupStage.COMPLETED, onStageSelected = {})
    }
}
