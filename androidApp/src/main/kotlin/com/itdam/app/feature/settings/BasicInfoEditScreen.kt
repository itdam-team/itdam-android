package com.itdam.app.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogButtons
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.component.showToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.feature.questionnaire.LoadState
import com.itdam.app.feature.signup.BasicInfoFields
import com.itdam.app.feature.signup.BasicInfoForm
import com.itdam.app.feature.signup.BirthDateSheet
import com.itdam.app.feature.signup.PreviewBasicInfoForm
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

/**
 * 06-02 정보수정, 저장한 기본 정보를 채워 열고 [저장하기]를 누르면 06-01로 돌아감 (High fi 정보 수정)
 * 입력 칸은 01-03과 같고, 아래의 로그아웃 · 탈퇴하기는 확인 팝업을 거쳐 01-01로 이동
 * 고친 값이 있으면 "저장하지 않고 나갈까요?" 팝업을 띄우고, 저장 중에는 뒤로 가기에 반응하지 않음
 */
@Composable
internal fun BasicInfoEditScreen(
    onSaved: () -> Unit,
    onSignedOut: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BasicInfoEditViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                BasicInfoEditEvent.Saved -> onSaved()

                BasicInfoEditEvent.SignedOut -> onSignedOut()

                // 토스트가 사라지기를 기다리면 다시 눌러 성공했을 때 이동이 늦어져 따로 띄움
                BasicInfoEditEvent.SaveFailed -> scope.launch { toastHostState.showSaveFailedToast() }

                BasicInfoEditEvent.LogoutFailed -> scope.launch { toastHostState.showToast(LOGOUT_FAILED) }

                BasicInfoEditEvent.WithdrawFailed -> scope.launch { toastHostState.showToast(WITHDRAW_FAILED) }
            }
        }
    }
    BackHandler(onBack = requestBack)

    BasicInfoEditScreen(
        uiState = uiState,
        actions =
            BasicInfoEditActions(
                onBack = requestBack,
                onRetry = viewModel::load,
                onChange = viewModel::changeForm,
                onOpenCalendar = viewModel::openCalendar,
                onAccountAction = viewModel::requestAccountAction,
                onSave = viewModel::save,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    if (uiState.isCalendarOpen) {
        BirthDateSheet(
            selectedDate = uiState.form.birthDate,
            today = uiState.today,
            onSelect = viewModel::selectBirthDate,
            onDismiss = viewModel::closeCalendar,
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
    when (uiState.accountDialog) {
        AccountDialog.LOGOUT -> {
            ItdamDialog(onDismiss = viewModel::dismissAccountDialog, title = LOGOUT_TITLE) {
                ItdamDialogButtons(
                    dismissText = CANCEL,
                    onDismiss = viewModel::dismissAccountDialog,
                    confirmText = LOGOUT,
                    onConfirm = viewModel::logout,
                )
            }
        }

        AccountDialog.WITHDRAW -> {
            ItdamDialog(onDismiss = viewModel::dismissAccountDialog, title = WITHDRAW_TITLE, message = WITHDRAW_MESSAGE) {
                ItdamDialogButtons(
                    dismissText = CANCEL,
                    onDismiss = viewModel::dismissAccountDialog,
                    confirmText = WITHDRAW,
                    onConfirm = viewModel::withdraw,
                )
            }
        }

        null -> {}
    }
}

/** 06-02 화면에서 사용자가 누르는 일 묶음 */
private class BasicInfoEditActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onChange: (change: (BasicInfoForm) -> BasicInfoForm) -> Unit,
    val onOpenCalendar: () -> Unit,
    val onAccountAction: (AccountDialog) -> Unit,
    val onSave: () -> Unit,
)

@Composable
private fun BasicInfoEditScreen(
    uiState: BasicInfoEditUiState,
    actions: BasicInfoEditActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.imePadding(),
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = actions.onBack) },
        bottomBar = { ItdamBottomButton(text = SAVE, onClick = actions.onSave, enabled = uiState.canSave) },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState.loadState) {
            LoadState.LoadFailed -> {
                ItdamLoadError(onRetry = actions.onRetry, modifier = contentModifier)
            }

            LoadState.Loading -> {
                ItdamLoadingPlaceholder(modifier = contentModifier)
            }

            LoadState.Loaded -> {
                Column(
                    modifier = contentModifier.verticalScroll(rememberScrollState()).padding(ItdamTheme.spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
                ) {
                    BasicInfoFields(form = uiState.form, onChange = actions.onChange, onOpenCalendar = actions.onOpenCalendar)
                    AccountActions(onAction = actions.onAccountAction)
                }
            }
        }
    }
}

/** 가운데의 "로그아웃 | 탈퇴하기", 글자가 커서 한 줄에 들어가지 않으면 줄을 바꿈 */
@Composable
private fun AccountActions(onAction: (AccountDialog) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        AccountActionText(text = LOGOUT, onClick = { onAction(AccountDialog.LOGOUT) })
        Text(
            text = SEPARATOR,
            style = ItdamTheme.typography.semiBold16,
            color = ItdamTheme.colors.textTertiary,
            modifier = Modifier.clearAndSetSemantics {},
        )
        AccountActionText(text = WITHDRAW, onClick = { onAction(AccountDialog.WITHDRAW) })
    }
}

@Composable
private fun AccountActionText(
    text: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .heightIn(min = MinTouchSize)
                // High fi 막대와 글자 사이 9를 sm으로 맞춤
                .contentPressClickable(onClick = onClick, touchPadding = PaddingValues(horizontal = ItdamTheme.spacing.sm)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = ItdamTheme.typography.semiBold16, color = ItdamTheme.colors.textTertiary)
    }
}

private const val TITLE = "정보 수정"
private const val SAVE = "저장하기"
private const val LOGOUT = "로그아웃"
private const val WITHDRAW = "탈퇴하기"
private const val CANCEL = "취소"
private const val SEPARATOR = "|"
private const val LOGOUT_TITLE = "로그아웃 하시겠어요?"

// 임시 - 탈퇴의 삭제 범위와 안내 문구 확정되면 교체
private const val WITHDRAW_TITLE = "탈퇴 하시겠어요?"
private const val WITHDRAW_MESSAGE = "지금까지 입력한 의료 데이터가 사라져요"

// 임시 - 로그아웃 · 탈퇴 실패 문구 확정되면 교체
private const val LOGOUT_FAILED = "로그아웃하지 못했어요"
private const val WITHDRAW_FAILED = "탈퇴하지 못했어요"

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_YEAR = 2026
private const val PREVIEW_MONTH = 12
private const val PREVIEW_DAY = 24

private val PreviewUiState =
    BasicInfoEditUiState(
        today = LocalDate(year = PREVIEW_YEAR, month = PREVIEW_MONTH, day = PREVIEW_DAY),
        loadState = LoadState.Loaded,
        savedForm = PreviewBasicInfoForm,
        form = PreviewBasicInfoForm,
    )

@Composable
private fun BasicInfoEditPreviewContent() {
    ItdamTheme {
        BasicInfoEditScreen(
            uiState = PreviewUiState,
            actions = BasicInfoEditActions({}, {}, {}, {}, {}, {}),
            toastHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview
@Composable
private fun BasicInfoEditScreenPreview() {
    BasicInfoEditPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun BasicInfoEditScreenLargeFontPreview() {
    BasicInfoEditPreviewContent()
}
