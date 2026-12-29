package com.itdam.app.feature.medication

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.theme.ItdamTheme
import org.koin.compose.viewmodel.koinViewModel

/**
 * 04-04 무슨 약인가요?, 약봉투 이름을 적고 사진으로 읽거나 [직접 등록]으로 04-05에서 약을 넣음
 * 04-05에서 저장 · 수정 · 삭제한 약봉투는 [MedicationRegisterViewModel]로 받아 카드에 반영, 카드의 연필은 그 약봉투를 고치러 감
 * 저장하지 않고 남은 새 약 등록이 있으면 열릴 때 "등록하던 약이 있어요" 팝업을 띄우고, 이어서 하면 [onResumeDraft]
 * [뒤로]와 시스템 뒤로 가기는 적어 둔 이름이 있으면 "저장하지 않고 나갈까요?" 팝업을 띄움
 */
@Composable
internal fun MedicationRegisterScreen(
    onCapture: (bundleName: String) -> Unit,
    onEnterDirectly: (bundleName: String) -> Unit,
    onEditBundle: (bundleId: String) -> Unit,
    onResumeDraft: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MedicationRegisterViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) { viewModel.checkDraft() }
    BackHandler(onBack = requestBack)

    MedicationRegisterScreen(
        uiState = uiState,
        onBundleNameChange = viewModel::changeBundleName,
        onCapture = { onCapture(uiState.bundleName.trim()) },
        onEnterDirectly = { onEnterDirectly(uiState.bundleName.trim()) },
        onEditBundle = onEditBundle,
        onNext = onNext,
        onBack = requestBack,
        modifier = modifier,
    )

    if (uiState.isResumeDialogOpen) {
        ResumeMedicationDialog(
            onStartNew = viewModel::startNew,
            onResume = {
                viewModel.dismissResumeDialog()
                onResumeDraft()
            },
            onDismiss = viewModel::dismissResumeDialog,
        )
    }
    if (uiState.isLeaveDialogOpen) {
        ItdamUnsavedChangesDialog(
            onDismiss = viewModel::dismissLeaveDialog,
            onLeave = {
                viewModel.dismissLeaveDialog()
                onBack()
            },
        )
    }
}

@Composable
private fun MedicationRegisterScreen(
    uiState: MedicationRegisterUiState,
    onBundleNameChange: (String) -> Unit,
    onCapture: () -> Unit,
    onEnterDirectly: () -> Unit,
    onEditBundle: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        // 키보드가 떠도 머리글과 아래 버튼이 보이도록 키보드 위 자리만 씀
        modifier = modifier.imePadding(),
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = onBack) },
        bottomBar = {
            MedicationBottomButton(
                text = NEXT,
                onClick = onNext,
                enabled = uiState.canGoNext,
                blockedReason = if (uiState.canGoNext) null else NO_BUNDLE_REASON,
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(all = ItdamTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
        ) {
            MedicationRegisterFields(
                bundleName = uiState.bundleName,
                canRegister = uiState.canRegister,
                onBundleNameChange = onBundleNameChange,
                onCapture = onCapture,
                onEnterDirectly = onEnterDirectly,
            )
            uiState.savedBundles.forEach { bundle ->
                MedicationBundleCard(bundle = bundle, onEdit = { onEditBundle(bundle.id) })
            }
        }
    }
}

private const val TITLE = "약 등록"
private const val NEXT = "다음으로"

// 임시 - 화면정의서에 이유 문구 없음, 문구 확정되면 교체
private const val NO_BUNDLE_REASON = "약봉투를 하나 이상 등록해 주세요"

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun MedicationRegisterPreviewContent(uiState: MedicationRegisterUiState) {
    ItdamTheme {
        MedicationRegisterScreen(
            uiState = uiState,
            onBundleNameChange = {},
            onCapture = {},
            onEnterDirectly = {},
            onEditBundle = {},
            onNext = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
private fun MedicationRegisterScreenPreview() {
    MedicationRegisterPreviewContent(MedicationRegisterUiState())
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun MedicationRegisterScreenLargeFontPreview() {
    MedicationRegisterPreviewContent(
        MedicationRegisterUiState(bundleName = "혈압약", savedBundles = listOf(PreviewMedicationBundle)),
    )
}
