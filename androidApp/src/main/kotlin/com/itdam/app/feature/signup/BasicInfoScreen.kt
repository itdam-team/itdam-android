package com.itdam.app.feature.signup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-03 기본 정보 입력, 이름 · 생년월일 · 성별을 채워야 [다음으로]가 켜지고 저장 뒤 01-04로 이동
 * 저장한 값이 있으면 채워서 열고, 불러오지 못하면 다시 시도 화면 표시
 * [뒤로]와 시스템 뒤로 가기는 저장하지 않은 입력이 있으면 "저장하지 않고 나갈까요?" 팝업을 띄움
 */
@Composable
internal fun BasicInfoScreen(
    onSaved: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BasicInfoViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                BasicInfoEvent.Saved -> onSaved()

                // 토스트가 사라지기를 기다리면 다시 눌러 저장에 성공했을 때 이동이 늦어져 따로 띄움
                BasicInfoEvent.SaveFailed -> launch { toastHostState.showSaveFailedToast() }
            }
        }
    }
    BackHandler(onBack = requestBack)

    BasicInfoScreen(
        uiState = uiState,
        actions =
            BasicInfoActions(
                onBack = requestBack,
                onRetry = viewModel::load,
                onChange = viewModel::changeForm,
                onOpenCalendar = viewModel::openCalendar,
                onSubmit = viewModel::submit,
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
}

/** 01-03 화면에서 사용자가 누르는 일 묶음 */
private class BasicInfoActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onChange: (change: (BasicInfoForm) -> BasicInfoForm) -> Unit,
    val onOpenCalendar: () -> Unit,
    val onSubmit: () -> Unit,
)

@Composable
private fun BasicInfoScreen(
    uiState: BasicInfoUiState,
    actions: BasicInfoActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        // 키보드가 떠도 머리글과 아래 버튼이 보이도록 키보드 위 자리만 씀
        modifier = modifier.imePadding(),
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = actions.onBack) },
        bottomBar = { ItdamBottomButton(text = NEXT, onClick = actions.onSubmit, enabled = uiState.canSubmit) },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState.loadState) {
            LoadState.Loading -> {
                ItdamLoadingPlaceholder(modifier = contentModifier)
            }

            LoadState.LoadFailed -> {
                ItdamLoadError(onRetry = actions.onRetry, modifier = contentModifier)
            }

            LoadState.Loaded -> {
                Column(modifier = contentModifier.verticalScroll(rememberScrollState()).padding(all = ItdamTheme.spacing.xl)) {
                    BasicInfoFields(form = uiState.form, onChange = actions.onChange, onOpenCalendar = actions.onOpenCalendar)
                }
            }
        }
    }
}

private const val TITLE = "기본 정보"
private const val NEXT = "다음으로"

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_TODAY_YEAR = 2026
private const val PREVIEW_TODAY_MONTH = 12
private const val PREVIEW_TODAY_DAY = 14

private val previewToday = LocalDate(year = PREVIEW_TODAY_YEAR, month = PREVIEW_TODAY_MONTH, day = PREVIEW_TODAY_DAY)
private val previewActions = BasicInfoActions({}, {}, {}, {}, {})

@Preview
@Composable
private fun BasicInfoScreenPreview() {
    ItdamTheme {
        BasicInfoScreen(
            uiState = BasicInfoUiState(today = previewToday, loadState = LoadState.Loaded),
            actions = previewActions,
            toastHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun BasicInfoScreenLargeFontPreview() {
    ItdamTheme {
        BasicInfoScreen(
            uiState = BasicInfoUiState(today = previewToday, loadState = LoadState.Loaded, form = PreviewBasicInfoForm),
            actions = previewActions,
            toastHostState = remember { SnackbarHostState() },
        )
    }
}
