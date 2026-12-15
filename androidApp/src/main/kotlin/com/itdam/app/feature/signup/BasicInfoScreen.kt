package com.itdam.app.feature.signup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.RhType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel

/**
 * 01-03 기본 정보 입력, 이름 · 생년월일 · 성별을 채워야 [다음]이 켜지고 저장 뒤 01-04로 이동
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
                onRhTypeSelect = viewModel::selectRhType,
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
    val onRhTypeSelect: (RhType?) -> Unit,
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
                    .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
        ) {
            Text(
                text = HEADER_TITLE,
                style = ItdamTheme.typography.semiBold24,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = HEADER_GUIDE, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
            ItdamTextField(
                value = uiState.name,
                onValueChange = actions.onNameChange,
                label = NAME_LABEL,
                placeholder = NAME_PLACEHOLDER,
                modifier = Modifier.fillMaxWidth(),
            )
            BirthDateField(date = uiState.birthDate, onClick = actions.onOpenCalendar)
            LabeledField(label = GENDER_LABEL) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
                    Gender.entries.forEach { gender ->
                        ItdamChip(
                            text = gender.label,
                            selected = uiState.gender == gender,
                            onClick = { actions.onGenderSelect(gender) },
                        )
                    }
                }
            }
            LabeledField(label = BLOOD_TYPE_LABEL) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    RhTypeBox(selected = uiState.rhType, onSelect = actions.onRhTypeSelect)
                    AboBloodType.entries.forEach { type ->
                        ItdamChip(
                            text = type.name,
                            selected = uiState.aboBloodType == type,
                            onClick = { actions.onAboBloodTypeToggle(type) },
                        )
                    }
                }
            }
        }
    }
}

/** 이름표가 위에 붙은 입력 묶음, #27 전 이름표 모양이라 #28에서 High fi 모양으로 맞춤 */
@Composable
private fun LabeledField(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        Text(text = label, style = ItdamTheme.typography.semiBold14, color = ItdamTheme.colors.textPrimary)
        content()
    }
}

/** 생년월일 칸, 글자로 치지 않고 눌러서 달력을 엶 */
@Composable
private fun BirthDateField(
    date: LocalDate?,
    onClick: () -> Unit,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)
    LabeledField(label = BIRTH_DATE_LABEL) {
        // ItdamTextField의 상자와 같은 모양으로 그림
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchSize)
                    .clip(shape)
                    .background(colors.bgSurface, shape)
                    .border(BorderWidth, colors.borderStrong, shape)
                    .clickable(role = Role.Button, onClick = onClick)
                    .padding(ItdamTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            Text(
                text = date?.toDisplayText() ?: BIRTH_DATE_PLACEHOLDER,
                style = ItdamTheme.typography.regular16,
                color = if (date == null) colors.textTertiary else colors.textPrimary,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            Text(text = CALENDAR_HINT, style = ItdamTheme.typography.regular14, color = colors.textSecondary)
        }
    }
}

/** Rh 목록 상자, 누르면 바로 아래에 [선택 안 함] · RH+ · RH- 목록이 펼쳐짐 (2026-12-14 사용자 결정) */
@Composable
private fun RhTypeBox(
    selected: RhType?,
    onSelect: (RhType?) -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)

    Box {
        Box(
            modifier =
                Modifier
                    .minimumInteractiveComponentSize()
                    .clip(shape)
                    .background(colors.bgSurface, shape)
                    .border(BorderWidth, colors.borderStrong, shape)
                    .clickable(role = Role.DropdownList) { isExpanded = true }
                    .padding(horizontal = ItdamTheme.spacing.md, vertical = ItdamTheme.spacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = (selected?.label ?: RH_PLACEHOLDER) + DROPDOWN_SUFFIX,
                style = ItdamTheme.typography.medium14,
                color = if (selected == null) colors.textTertiary else colors.textPrimary,
            )
        }
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
            containerColor = colors.bgSurface,
        ) {
            (listOf(null) + RhType.entries).forEach { type ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = type?.label ?: RH_NONE,
                            style = ItdamTheme.typography.medium14,
                            color = colors.textPrimary,
                        )
                    },
                    onClick = {
                        isExpanded = false
                        onSelect(type)
                    },
                )
            }
        }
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

// 화면정의서 01-03 그림의 "1958. 3. 2" 형식
private fun LocalDate.toDisplayText(): String = "$year. ${month.number}. $day"

private const val TITLE = "기본 정보"
private const val HEADER_TITLE = "기본 정보를 알려 주세요"
private const val HEADER_GUIDE = "건강 카드와 진료 요약의 머리말에 쓰여요."
private const val NAME_LABEL = "이름"
private const val NAME_PLACEHOLDER = "이름"
private const val BIRTH_DATE_LABEL = "생년월일"
private const val BIRTH_DATE_PLACEHOLDER = "날짜를 골라 주세요"
private const val CALENDAR_HINT = "달력 ∨"
private const val GENDER_LABEL = "성별"
private const val BLOOD_TYPE_LABEL = "혈액형"
private const val DROPDOWN_SUFFIX = " ∨"
private const val NEXT = "다음"

// 임시 - 디자인 나오면 교체, Rh를 고르기 전 상자 글자 (2026-12-14 사용자 결정)
private const val RH_PLACEHOLDER = "Rh"

// 임시 - 문구 확정되면 교체, Rh를 다시 비우는 목록 줄 (2026-12-14 사용자 결정)
private const val RH_NONE = "선택 안 함"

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
