package com.itdam.app.feature.signup

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamCheckbox
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.checkPressToggleable
import com.itdam.app.designsystem.component.iconPressClickable
import com.itdam.app.designsystem.component.iconPressIndication
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.component.showToast
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.ConsentDocumentType
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-02 서비스 이용 동의, 온보딩에서 [약관 동의하고 시작하기]를 누르면 동의 시트를 엶
 * 시트에서 필수 동의를 모두 체크해야 [동의하고 시작하기]가 켜지고 저장 뒤 01-03으로 이동
 * 시스템 뒤로 가기는 시트가 열려 있으면 시트를 먼저 닫고, 아니면 저장하지 않고 01-01로 돌아감
 */
@Composable
internal fun ServiceConsentScreen(
    onSaved: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ServiceConsentViewModel = koinViewModel(),
    termsViewModel: TermsFullTextViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    // 저장 실패 토스트는 동의 시트에서 [동의하고 시작하기]를 누른 뒤에만 떠서 시트 안에 표시
    val sheetToastHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ServiceConsentEvent.Saved -> {
                    onSaved()
                }

                // 토스트가 떠 있는 동안 다음 이동이 밀리지 않도록 따로 띄움
                ServiceConsentEvent.SaveFailed -> {
                    scope.launch { sheetToastHostState.showSaveFailedToast() }
                }

                ServiceConsentEvent.DocumentsChanged -> {
                    termsViewModel.reload()
                    scope.launch { sheetToastHostState.showToast(DOCUMENTS_CHANGED_TOAST) }
                }
            }
        }
    }
    // 시트를 닫으면 남은 토스트를 지워 다시 열 때 이전 토스트가 뜨지 않게 함
    LaunchedEffect(uiState.isConsentSheetOpen) {
        if (!uiState.isConsentSheetOpen) sheetToastHostState.currentSnackbarData?.dismiss()
    }
    BackHandler(onBack = onBack)

    OnboardingContent(onStart = viewModel::openConsentSheet, modifier = modifier)

    if (uiState.isConsentSheetOpen) {
        ItdamBottomSheet(
            onDismiss = viewModel::closeConsentSheet,
            title = SHEET_TITLE,
            toastHostState = sheetToastHostState,
            dismissible = !uiState.isSaving,
        ) {
            ConsentSheetContent(
                uiState = uiState,
                actions =
                    ConsentSheetActions(
                        onToggleTerm = viewModel::toggleTerm,
                        onToggleAll = viewModel::toggleAll,
                        onOpenFullText = termsViewModel::open,
                        onSubmit = viewModel::submit,
                    ),
            )
        }
    }
    TermsFullTextHost(viewModel = termsViewModel, toastHostState = sheetToastHostState)
}

/** 01-02 동의 시트에서 사용자가 누르는 일 묶음 */
private class ConsentSheetActions(
    val onToggleTerm: (ConsentTerm) -> Unit,
    val onToggleAll: () -> Unit,
    val onOpenFullText: (document: ConsentDocumentType, title: String) -> Unit,
    val onSubmit: () -> Unit,
)

/** 01-02 온보딩, 캐릭터 그림 · 제목 · 사용 요약 세 줄과 [약관 동의하고 시작하기] 표시 */
@Composable
private fun OnboardingContent(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgCanvas,
        bottomBar = { ItdamBottomButton(text = START, onClick = onStart) },
    ) { innerPadding ->
        // High fi처럼 내용을 상태 표시줄과 버튼 사이 가운데에 두되, 글자가 커서 넘치면 화면 전체를 스크롤
        BoxWithConstraints(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            Column(
                modifier =
                    Modifier
                        .heightIn(min = maxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.lg),
            ) {
                Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
                Image(
                    painter = painterResource(R.drawable.img_doctor),
                    // 꾸미는 그림이라 화면 읽기에서 건너뜀
                    contentDescription = null,
                    modifier = Modifier.padding(horizontal = ItdamTheme.spacing.sm),
                )
                Spacer(modifier = Modifier.height(ItdamTheme.spacing.lg))
                Text(
                    text = HEADER_TITLE,
                    style = ItdamTheme.typography.semiBold24,
                    color = ItdamTheme.colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                // High fi 36, 간격 토큰에 맞는 값이 없어 xl + lg로 맞춤
                Spacer(modifier = Modifier.height(ItdamTheme.spacing.xl + ItdamTheme.spacing.lg))
                UsageSummary()
                Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
            }
        }
    }
}

/** 사용 요약 줄 하나, 왼쪽 아이콘과 아이콘 칸 바탕색 */
private data class UsageSummaryLine(
    val title: String,
    val description: String,
    @param:DrawableRes val iconRes: Int,
    val iconColor: Color,
    val iconBackground: Color,
)

private val usageSummaryLines: List<UsageSummaryLine> =
    listOf(
        UsageSummaryLine(
            title = "이런 걸 기억해요",
            description = "기본 정보, 문진 답변, 먹는 약, 진료 메모",
            iconRes = R.drawable.ic_onboarding_record,
            iconColor = ItdamPalette.primary500,
            iconBackground = ItdamPalette.primary50,
        ),
        UsageSummaryLine(
            title = "이렇게 쓰여요",
            description = "진료 준비를 돕고, 건강 카드로 정리해요",
            iconRes = R.drawable.ic_onboarding_card,
            iconColor = ItdamPalette.secondary500,
            iconBackground = ItdamPalette.secondary50,
        ),
        UsageSummaryLine(
            title = "그만 쓰고 싶다면",
            description = "더보기 > 기본 정보 수정에서 탈퇴할 수 있어요",
            iconRes = R.drawable.ic_onboarding_account,
            iconColor = ItdamPalette.gray600,
            iconBackground = ItdamPalette.gray100,
        ),
    )

@Composable
private fun UsageSummary() {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        usageSummaryLines.forEach { line -> UsageSummaryRow(line) }
    }
}

@Composable
private fun UsageSummaryRow(line: UsageSummaryLine) {
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(ItdamTheme.colors.bgSurface, shape)
                .border(BorderWidth, SummaryBorderColor, shape)
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        Box(
            modifier =
                Modifier
                    .size(SummaryIconBoxSize)
                    .background(line.iconBackground, RoundedCornerShape(ItdamTheme.radius.md)),
            contentAlignment = Alignment.Center,
        ) {
            // 제목이 같은 뜻을 전하므로 화면 읽기에서 건너뜀
            Icon(
                painter = painterResource(line.iconRes),
                contentDescription = null,
                tint = line.iconColor,
                modifier = Modifier.size(SummaryIconSize),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xxs)) {
            Text(text = line.title, style = ItdamTheme.typography.semiBold16, color = ItdamTheme.colors.textPrimary)
            Text(text = line.description, style = ItdamTheme.typography.regular14, color = SummaryDescriptionColor)
        }
    }
}

/** 01-02 동의 시트 내용, 동의 줄 네 개 · [전체 동의하기] · [동의하고 시작하기] 표시 */
@Composable
private fun ConsentSheetContent(
    uiState: ServiceConsentUiState,
    actions: ConsentSheetActions,
) {
    // 글자가 커지면 시트보다 길어져 시트 안을 스크롤
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
            ConsentTerm.entries.forEach { term ->
                ConsentRow(
                    text = term.label + REQUIRED_SUFFIX,
                    checked = term in uiState.agreedTerms,
                    onToggle = { actions.onToggleTerm(term) },
                    onOpenFullText = term.document?.let { document -> { actions.onOpenFullText(document, term.label) } },
                )
            }
        }
        AgreeAllRow(checked = uiState.isAllAgreed, onToggle = actions.onToggleAll)
        HorizontalDivider(thickness = BorderWidth, color = DividerColor, modifier = Modifier.fillSheetWidth())
        ItdamButton(
            text = SUBMIT,
            onClick = actions.onSubmit,
            enabled = uiState.canSubmit,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 동의 줄 하나, 줄을 누르면 체크가 바뀌고 오른쪽 화살표를 누르면 전문을 엶 */
@Composable
private fun ConsentRow(
    text: String,
    checked: Boolean,
    onToggle: () -> Unit,
    onOpenFullText: (() -> Unit)?,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = ConsentRowHeight)
                .clip(shape)
                .background(colors.bgSurface, shape)
                .border(BorderWidth, colors.borderDefault, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier =
                Modifier
                    .weight(FILL_REMAINING_WEIGHT)
                    .heightIn(min = ConsentRowHeight)
                    .checkPressToggleable(value = checked, interactionSource = interactionSource, onValueChange = { onToggle() })
                    .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            ItdamCheckbox(checked = checked, onCheckedChange = null, modifier = Modifier.iconPressIndication(interactionSource))
            Text(text = text, style = ItdamTheme.typography.medium14, color = colors.textSecondary)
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
                .iconPressClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right_small),
            contentDescription = contentDescription,
            tint = ItdamTheme.colors.iconDefault,
            modifier = Modifier.size(ArrowIconSize),
        )
    }
}

/** [전체 동의하기], 동의 줄 아래 테두리 없는 줄로 두고 누르면 네 줄을 한꺼번에 체크하거나 풂 */
@Composable
private fun AgreeAllRow(
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchSize)
                .checkPressToggleable(value = checked, interactionSource = interactionSource, onValueChange = { onToggle() })
                .padding(horizontal = ItdamTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        ItdamCheckbox(checked = checked, onCheckedChange = null, modifier = Modifier.iconPressIndication(interactionSource))
        Text(text = AGREE_ALL, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
    }
}

/** 시트의 좌우 여백을 넘어 시트 끝에서 끝까지 채움 */
@Composable
private fun Modifier.fillSheetWidth(): Modifier {
    val sidePadding = ItdamTheme.spacing.xl
    return layout { measurable, constraints ->
        val extra = sidePadding.roundToPx() * 2
        val width = constraints.maxWidth + extra
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
    }
}

/** 동의 줄 높이, High fi 55.6 */
private val ConsentRowHeight = 56.dp

/** 버튼 위 구분선 색, High fi #DDDDDD에 가까운 다른 화면의 구분선과 같은 색 */
private val DividerColor = ItdamPalette.gray200

/** 요약 줄 왼쪽 아이콘 칸 크기, High fi 44 */
private val SummaryIconBoxSize = 44.dp

/** 아이콘 칸 안의 아이콘 크기 */
private val SummaryIconSize = 24.dp

// High fi #F5F5F5 · #888888, 맞는 색 역할이 없어 가장 가까운 원색 gray100 · gray500을 씀
private val SummaryBorderColor = ItdamPalette.gray100
private val SummaryDescriptionColor = ItdamPalette.gray500

/** 동의 줄 오른쪽 화살표 크기, High fi 14 */
private val ArrowIconSize = 14.dp

private const val HEADER_TITLE = "잇담과 함께 손쉬운\n진료 기록을 시작해보세요"
private const val START = "약관 동의하고 시작하기"
private const val SHEET_TITLE = "서비스 이용 약관"
private const val AGREE_ALL = "전체 동의하기"

/** 01-02 · 05-03에서 동의하는 사이 문서가 바뀌었을 때의 토스트, 임시 - 문구 확정되면 교체 */
internal const val DOCUMENTS_CHANGED_TOAST = "약관이 바뀌었어요. 다시 확인해 주세요"

private const val REQUIRED_SUFFIX = " (필수)"
private const val SUBMIT = "동의하고 시작하기"

// 임시 - 화면 읽기 문구 확정되면 교체, 화살표에 붙는 설명
private const val FULL_TEXT_DESCRIPTION_SUFFIX = " 전문 보기"

private const val LARGE_FONT_SCALE = 2f

private val previewSheetActions = ConsentSheetActions({}, {}, { _, _ -> }, {})

@Preview
@Composable
private fun ServiceConsentOnboardingPreview() {
    ItdamTheme {
        OnboardingContent(onStart = {})
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun ServiceConsentOnboardingLargeFontPreview() {
    ItdamTheme {
        OnboardingContent(onStart = {})
    }
}

@Preview
@Composable
private fun ConsentSheetContentPreview() {
    ItdamTheme {
        Column(modifier = Modifier.background(ItdamTheme.colors.bgSurface).padding(ItdamTheme.spacing.xl)) {
            ConsentSheetContent(
                uiState = ServiceConsentUiState(agreedTerms = setOf(ConsentTerm.FOURTEEN_OR_OLDER)),
                actions = previewSheetActions,
            )
        }
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun ConsentSheetContentLargeFontPreview() {
    ItdamTheme {
        Column(modifier = Modifier.background(ItdamTheme.colors.bgSurface).padding(ItdamTheme.spacing.xl)) {
            ConsentSheetContent(
                uiState = ServiceConsentUiState(agreedTerms = ConsentTerm.entries.toSet()),
                actions = previewSheetActions,
            )
        }
    }
}
