package com.itdam.app.feature.signup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.component.ItdamDateField
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.RhType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-03 기본 정보 입력, 이름 · 생년월일 · 성별을 채워야 [다음으로]가 켜지고 저장 뒤 01-04로 이동
 * [뒤로]와 시스템 뒤로 가기는 입력이 있으면 "저장하지 않고 나갈까요?" 팝업을 띄움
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
                BasicInfoEvent.SaveFailed -> toastHostState.showSaveFailedToast()
            }
        }
    }
    BackHandler(onBack = requestBack)

    BasicInfoScreen(
        uiState = uiState,
        actions =
            BasicInfoActions(
                onBack = requestBack,
                onNameChange = viewModel::changeName,
                onOpenCalendar = viewModel::openCalendar,
                onGenderSelect = viewModel::selectGender,
                onAboBloodTypeToggle = viewModel::toggleAboBloodType,
                onRhTypeToggle = viewModel::toggleRhType,
                onSubmit = viewModel::submit,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    if (uiState.isCalendarOpen) {
        BirthDateSheet(
            selectedDate = uiState.birthDate,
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
    val onNameChange: (String) -> Unit,
    val onOpenCalendar: () -> Unit,
    val onGenderSelect: (Gender) -> Unit,
    val onAboBloodTypeToggle: (AboBloodType) -> Unit,
    val onRhTypeToggle: (RhType) -> Unit,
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
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = actions.onBack) },
        bottomBar = { ItdamBottomButton(text = NEXT, onClick = actions.onSubmit, enabled = uiState.canSubmit) },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(all = ItdamTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
        ) {
            Text(
                text = HEADER_TITLE,
                style = ItdamTheme.typography.semiBold20,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            ItdamTextField(
                value = uiState.name,
                onValueChange = actions.onNameChange,
                label = NAME_LABEL,
                placeholder = NAME_PLACEHOLDER,
                modifier = Modifier.fillMaxWidth(),
            )
            ItdamDateField(
                value = uiState.birthDate?.toDisplayText(),
                placeholder = BIRTH_DATE_PLACEHOLDER,
                onClick = actions.onOpenCalendar,
                label = BIRTH_DATE_LABEL,
                modifier = Modifier.fillMaxWidth(),
            )
            LabeledField(label = GENDER_LABEL) {
                ChipRow {
                    Gender.entries.forEach { gender ->
                        ItdamChip(
                            text = gender.label,
                            selected = uiState.gender == gender,
                            role = Role.RadioButton,
                            onClick = { actions.onGenderSelect(gender) },
                        )
                    }
                }
            }
            LabeledField(label = BLOOD_TYPE_LABEL) {
                ChipRow {
                    RhType.entries.forEach { type ->
                        ItdamChip(
                            text = type.label,
                            selected = uiState.rhType == type,
                            role = Role.RadioButton,
                            onClick = { actions.onRhTypeToggle(type) },
                        )
                    }
                }
                ChipRow {
                    aboChipOrder.forEach { type ->
                        ItdamChip(
                            text = type.label,
                            selected = uiState.aboBloodType == type,
                            role = Role.RadioButton,
                            onClick = { actions.onAboBloodTypeToggle(type) },
                        )
                    }
                }
            }
        }
    }
}

/** 이름표가 위에 붙은 칩 묶음, 이름표는 입력 칸 이름표와 같은 모양 (High fi Text Input 기준) */
@Composable
private fun LabeledField(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        Text(text = label, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textTertiary)
        content()
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        content()
    }
}

private val Gender.label: String
    get() =
        when (this) {
            Gender.MALE -> "남"
            Gender.FEMALE -> "여"
        }

private val RhType.label: String
    get() =
        when (this) {
            RhType.POSITIVE -> "RH+"
            RhType.NEGATIVE -> "RH-"
        }

/** ABO 칩 순서, High fi대로 O형을 AB형 앞에 둠 (2026-12-16 사용자 결정) */
private val aboChipOrder = listOf(AboBloodType.A, AboBloodType.B, AboBloodType.O, AboBloodType.AB)

private val AboBloodType.label: String
    get() =
        when (this) {
            AboBloodType.A -> "A형"
            AboBloodType.B -> "B형"
            AboBloodType.O -> "O형"
            AboBloodType.AB -> "AB형"
        }

// High fi 채운 화면의 "2000.00.00" 형식, 월 · 일은 두 자리로 채움 (2026-12-16 사용자 결정)
private fun LocalDate.toDisplayText(): String = "$year$DATE_SEPARATOR${month.number.toTwoDigits()}$DATE_SEPARATOR${day.toTwoDigits()}"

private fun Int.toTwoDigits(): String = toString().padStart(TWO_DIGITS, ZERO_PAD)

private const val TITLE = "기본 정보"
private const val HEADER_TITLE = "환자 정보"
private const val NAME_LABEL = "이름"
private const val NAME_PLACEHOLDER = "이름"
private const val BIRTH_DATE_LABEL = "생년월일"
private const val BIRTH_DATE_PLACEHOLDER = "날짜를 골라 주세요"
private const val GENDER_LABEL = "성별"
private const val BLOOD_TYPE_LABEL = "혈액형"
private const val NEXT = "다음으로"
private const val DATE_SEPARATOR = "."
private const val TWO_DIGITS = 2
private const val ZERO_PAD = '0'

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_NAME = "홍길동"
private const val PREVIEW_BIRTH_YEAR = 1958
private const val PREVIEW_BIRTH_MONTH = 3
private const val PREVIEW_BIRTH_DAY = 2
private const val PREVIEW_TODAY_YEAR = 2026
private const val PREVIEW_TODAY_MONTH = 12
private const val PREVIEW_TODAY_DAY = 14

private val previewToday = LocalDate(year = PREVIEW_TODAY_YEAR, month = PREVIEW_TODAY_MONTH, day = PREVIEW_TODAY_DAY)
private val previewActions = BasicInfoActions({}, {}, {}, {}, {}, {}, {})

@Preview
@Composable
private fun BasicInfoScreenPreview() {
    ItdamTheme {
        BasicInfoScreen(
            uiState = BasicInfoUiState(today = previewToday),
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
            uiState =
                BasicInfoUiState(
                    today = previewToday,
                    name = PREVIEW_NAME,
                    birthDate = LocalDate(year = PREVIEW_BIRTH_YEAR, month = PREVIEW_BIRTH_MONTH, day = PREVIEW_BIRTH_DAY),
                    gender = Gender.MALE,
                    aboBloodType = AboBloodType.A,
                    rhType = RhType.POSITIVE,
                ),
            actions = previewActions,
            toastHostState = remember { SnackbarHostState() },
        )
    }
}
