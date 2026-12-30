package com.itdam.app.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.SignupStage

/** debug 빌드이면서 mock 저장소일 때만 있는 값, 06-01 맨 아래 debug 버튼이 가입 단계 화면을 열 때 사용 */
internal val LocalOpenDebugSignupStage = compositionLocalOf<(() -> Unit)?> { null }

/**
 * debug 빌드이면서 mock 저장소일 때만 쓰는 가입 단계 바꾸기 화면
 * 단계를 고르면 시작 화면부터 다시 시작해 첫 화면 분기 확인, 화면정의서에 없어 번호 없음
 * [failsEnvelopeRead]를 켜면 약봉투 사진을 읽지 못한 화면을 확인할 수 있음, 앱을 다시 열면 꺼짐
 */
@Composable
internal fun DebugSignupStageScreen(
    currentStage: SignupStage,
    onStageSelected: (SignupStage) -> Unit,
    failsEnvelopeRead: Boolean,
    onFailsEnvelopeReadChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // mock 저장소의 값은 화면이 지켜보지 않아 스위치 모양은 따로 기억
    var isFailing by remember { mutableStateOf(failsEnvelopeRead) }
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier =
                Modifier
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
                val target = startDestinationOf(stage).info
                OutlinedButton(onClick = { onStageSelected(stage) }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text =
                            stageLabels.getValue(stage) + ARROW_SEPARATOR + target.number + NUMBER_TITLE_SEPARATOR +
                                target.title,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Row(
                modifier =
                    Modifier.fillMaxWidth().toggleable(
                        value = isFailing,
                        role = Role.Switch,
                        onValueChange = {
                            isFailing = it
                            onFailsEnvelopeReadChange(it)
                        },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ItemSpacing),
            ) {
                Text(text = ENVELOPE_FAIL_TEXT, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = isFailing, onCheckedChange = null)
            }
        }
    }
}

/** 06-01 맨 아래 debug 버튼, debug 빌드이면서 mock 저장소일 때만 표시 */
@Composable
internal fun DebugSignupStageButton(modifier: Modifier = Modifier) {
    val openDebugSignupStage = LocalOpenDebugSignupStage.current ?: return
    OutlinedButton(onClick = openDebugSignupStage, modifier = modifier.fillMaxWidth()) {
        Text(text = DEBUG_BUTTON_TEXT, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

private val stageLabels =
    mapOf(
        SignupStage.NOT_LOGGED_IN to "로그인 전",
        SignupStage.CONSENT_PENDING to "동의 전",
        SignupStage.BASIC_INFO_PENDING to "기본 정보 전",
        SignupStage.COMPLETED to "가입 완료",
    )

private const val DEBUG_TITLE = "DEBUG · 가입 단계 바꾸기"
private const val DEBUG_BUTTON_TEXT = "DEBUG · 가입 단계 바꾸기"
private const val DEBUG_DESCRIPTION = "단계를 고르면 시작 화면부터 다시 시작해요."
private const val ENVELOPE_FAIL_TEXT = "약봉투 글자 읽기 실패"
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
        DebugSignupStageScreen(
            currentStage = SignupStage.NOT_LOGGED_IN,
            onStageSelected = {},
            failsEnvelopeRead = false,
            onFailsEnvelopeReadChange = {},
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun DebugSignupStageScreenLargeFontPreview() {
    ItdamTheme {
        DebugSignupStageScreen(
            currentStage = SignupStage.COMPLETED,
            onStageSelected = {},
            failsEnvelopeRead = true,
            onFailsEnvelopeReadChange = {},
        )
    }
}
