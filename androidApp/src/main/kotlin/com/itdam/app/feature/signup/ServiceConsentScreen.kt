package com.itdam.app.feature.signup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.component.ItdamCheckbox
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-02 서비스 이용 동의, 필수 동의를 모두 체크해야 [동의하고 시작하기]가 켜지고 저장 뒤 01-03으로 이동
 * [뒤로]와 시스템 뒤로 가기는 저장하지 않고 01-01로 돌아감, 체크는 다시 누르면 되는 입력이라 확인 팝업 없음 (2026-12-14 사용자 결정)
 */
@Composable
internal fun ServiceConsentScreen(
    onSaved: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ServiceConsentViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ServiceConsentEvent.Saved -> onSaved()
                ServiceConsentEvent.SaveFailed -> toastHostState.showSaveFailedToast()
            }
        }
    }
    BackHandler(onBack = onBack)

    ServiceConsentScreen(
        uiState = uiState,
        actions =
            ServiceConsentActions(
                onBack = onBack,
                onToggleTerm = viewModel::toggleTerm,
                onToggleAll = viewModel::toggleAll,
                onOpenFullText = viewModel::openFullText,
                onSubmit = viewModel::submit,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    uiState.openedTerm?.let { term ->
        ItdamBottomSheet(onDismiss = viewModel::closeFullText, title = term.label) {
            // 임시 - 약관 전문 나오면 교체 (2026-12-14 사용자 결정)
            Text(text = FULL_TEXT_PLACEHOLDER, style = ItdamTheme.typography.regular16, color = ItdamTheme.colors.textPrimary)
        }
    }
}

/** 01-02 화면에서 사용자가 누르는 일 묶음 */
private class ServiceConsentActions(
    val onBack: () -> Unit,
    val onToggleTerm: (ConsentTerm) -> Unit,
    val onToggleAll: () -> Unit,
    val onOpenFullText: (ConsentTerm) -> Unit,
    val onSubmit: () -> Unit,
)

@Composable
private fun ServiceConsentScreen(
    uiState: ServiceConsentUiState,
    actions: ServiceConsentActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = actions.onBack) },
        bottomBar = { ItdamBottomButton(text = SUBMIT, onClick = actions.onSubmit, enabled = uiState.canSubmit) },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        // 동의 줄을 화면 아래쪽에 두되, 글자가 커서 넘치면 화면 전체를 스크롤
        BoxWithConstraints(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            Column(
                modifier =
                    Modifier
                        .heightIn(min = maxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
            ) {
                ConsentHeader()
                UsageSummary()
                Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
                ConsentRows(uiState = uiState, actions = actions)
            }
        }
    }
}

@Composable
private fun ConsentHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
        Text(
            text = HEADER_TITLE,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(text = HEADER_GUIDE, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
    }
}

// 임시 - 문구 확정되면 교체, 화면정의서 01-02의 예시 문구 (문구 확인 필요)
private val usageSummaryLines: List<Pair<String, String>> =
    listOf(
        "모으는 것" to "문진 내용, 먹는 약, 진료 메모",
        "쓰는 곳" to "진료 준비와 건강 카드",
        "철회" to "설정에서 언제든 할 수 있어요",
    )

// 요약 줄 왼쪽 아이콘은 디자인에서 나오면 넣음 (2026-12-14 사용자 결정)
@Composable
private fun UsageSummary() {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        usageSummaryLines.forEach { (title, description) ->
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(ItdamTheme.colors.bgSurfaceSubtle, RoundedCornerShape(ItdamTheme.radius.xs))
                        .padding(ItdamTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xxs),
            ) {
                Text(text = title, style = ItdamTheme.typography.semiBold16, color = ItdamTheme.colors.textPrimary)
                Text(text = description, style = ItdamTheme.typography.regular12, color = ItdamTheme.colors.textSecondary)
            }
        }
    }
}

@Composable
private fun ConsentRows(
    uiState: ServiceConsentUiState,
    actions: ServiceConsentActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        ConsentRow(
            text = AGREE_ALL,
            checked = uiState.isAllAgreed,
            onToggle = actions.onToggleAll,
            isHighlighted = true,
        )
        ConsentTerm.entries.forEach { term ->
            ConsentRow(
                text = term.label + REQUIRED_SUFFIX,
                checked = term in uiState.agreedTerms,
                onToggle = { actions.onToggleTerm(term) },
                onOpenFullText = if (term.hasFullText) ({ actions.onOpenFullText(term) }) else null,
            )
        }
        Text(text = HEALTH_INFORMATION_GUIDE, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
    }
}

/** 동의 줄 하나, 줄을 누르면 체크가 바뀌고 오른쪽 화살표를 누르면 전문을 엶 */
@Composable
private fun ConsentRow(
    text: String,
    checked: Boolean,
    onToggle: () -> Unit,
    isHighlighted: Boolean = false,
    onOpenFullText: (() -> Unit)? = null,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)
    val rowStyle =
        if (isHighlighted) {
            Modifier.background(colors.bgSurfaceSubtle, shape)
        } else {
            Modifier
                .background(colors.bgSurface, shape)
                .border(BorderWidth, colors.borderStrong, shape)
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchSize)
                .clip(shape)
                .then(rowStyle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier =
                Modifier
                    .weight(FILL_REMAINING_WEIGHT)
                    .heightIn(min = MinTouchSize)
                    .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
                    .padding(horizontal = ItdamTheme.spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        ) {
            ItdamCheckbox(checked = checked, onCheckedChange = null)
            Text(text = text, style = ItdamTheme.typography.medium16, color = colors.textPrimary)
        }
        onOpenFullText?.let { FullTextButton(contentDescription = text + FULL_TEXT_DESCRIPTION_SUFFIX, onClick = it) }
    }
}

@Composable
private fun FullTextButton(
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(MinTouchSize)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = contentDescription,
            tint = ItdamTheme.colors.iconDefault,
            modifier = Modifier.size(ArrowIconSize),
        )
    }
}

/** 동의 줄 오른쪽 화살표 크기, 피그마 24 ÷ 1.5 */
private val ArrowIconSize = 16.dp

private const val TITLE = "서비스 이용 동의"
private const val HEADER_TITLE = "잇담은 이렇게 사용해요"
private const val HEADER_GUIDE = "기록을 시작하기 전에 확인해 주세요."
private const val AGREE_ALL = "모두 동의"
private const val REQUIRED_SUFFIX = " (필수)"
private const val HEALTH_INFORMATION_GUIDE = "문진에 적은 내용과 건강기록을 진료 준비에 사용해요."
private const val SUBMIT = "동의하고 시작하기"

// 임시 - 약관 전문 나오면 교체 (2026-12-14 사용자 결정)
private const val FULL_TEXT_PLACEHOLDER = "전문은 준비 중이에요"

// 임시 - 화면 읽기 문구 확정되면 교체, 화살표에 붙는 설명
private const val FULL_TEXT_DESCRIPTION_SUFFIX = " 전문 보기"

private const val LARGE_FONT_SCALE = 2f

private val previewActions = ServiceConsentActions({}, {}, {}, {}, {})

@Preview
@Composable
private fun ServiceConsentScreenPreview() {
    ItdamTheme {
        ServiceConsentScreen(
            uiState = ServiceConsentUiState(agreedTerms = setOf(ConsentTerm.FOURTEEN_OR_OLDER)),
            actions = previewActions,
            toastHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun ServiceConsentScreenLargeFontPreview() {
    ItdamTheme {
        ServiceConsentScreen(
            uiState = ServiceConsentUiState(agreedTerms = ConsentTerm.entries.toSet()),
            actions = previewActions,
            toastHostState = remember { SnackbarHostState() },
        )
    }
}
