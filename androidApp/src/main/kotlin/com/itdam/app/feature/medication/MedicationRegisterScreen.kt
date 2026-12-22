package com.itdam.app.feature.medication

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.rule.summary
import com.itdam.app.feature.home.monthDayText
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

/**
 * 04-04 무슨 약인가요?, 약봉투 이름을 적고 사진으로 읽거나 [직접 등록]으로 04-05에서 약을 넣음
 * 04-05에서 저장 · 수정 · 삭제한 약봉투는 [MedicationRegisterViewModel]로 받아 카드에 반영, 카드의 연필은 그 약봉투를 고치러 감
 * [뒤로]와 시스템 뒤로 가기는 적어 둔 이름이 있으면 "저장하지 않고 나갈까요?" 팝업을 띄움
 */
@Composable
internal fun MedicationRegisterScreen(
    onCapture: (bundleName: String) -> Unit,
    onEnterDirectly: (bundleName: String) -> Unit,
    onEditBundle: (bundleId: String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MedicationRegisterViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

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
            ItdamTextField(
                value = uiState.bundleName,
                onValueChange = onBundleNameChange,
                label = BUNDLE_NAME_LABEL,
                placeholder = BUNDLE_NAME_PLACEHOLDER,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!uiState.canRegister) {
                Text(text = NO_NAME_REASON, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
            }
            MedicationAddButton(text = CAPTURE, onClick = onCapture, enabled = uiState.canRegister, icon = MedicationAddIcon.Pill)
            // 사진이 휴대폰 밖으로 나가는 것을 누르기 전에 알 수 있도록 항상 보임
            Text(text = PHOTO_NOTICE, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
            MedicationAddButton(text = ENTER_DIRECTLY, onClick = onEnterDirectly, enabled = uiState.canRegister)
            uiState.savedBundles.forEach { bundle ->
                MedicationBundleCard(bundle = bundle, onEdit = { onEditBundle(bundle.id) })
            }
        }
    }
}

/** 저장한 약봉투 카드, 이름 옆 칩은 먹기 시작한 날과 모든 약이 같을 때의 횟수 · 일수, 아래 칩은 든 약의 용법과 시간대 */
@Composable
internal fun MedicationBundleCard(
    bundle: MedicationBundle,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    val summary = bundle.summary
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(ItdamTheme.colors.bgSurface, shape)
                .border(BorderWidth, ItdamTheme.colors.borderDefault, shape)
                .padding(ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        MedicationTitleRow(
            title = bundle.name,
            chipText = bundle.startText(),
            onEdit = onEdit,
            editDescription = "${bundle.name} $EDIT_DESCRIPTION",
        )
        InfoTags(tags = summary.timings.map { it.text() } + summary.timeSlots.map { it.text() })
    }
}

/** 「복용 시작: 12월 6일 / 1일 3회 7일분」, 약마다 다른 횟수나 일수는 뺌 */
internal fun MedicationBundle.startText(): String {
    val amount =
        listOfNotNull(
            summary.timesPerDay?.let { "$TIMES_PREFIX $it$TIMES_SUFFIX" },
            summary.days?.let { "$it$DAYS_SUFFIX" },
        ).joinToString(" ")
    val start = "$START_PREFIX ${startDate.monthDayText()}"
    return if (amount.isEmpty()) start else "$start$AMOUNT_SEPARATOR$amount"
}

private const val TITLE = "약 등록"
private const val CAPTURE = "약봉투 사진으로 등록하기"
private const val PHOTO_NOTICE = "사진은 글자를 읽기 위해 잇담 서버로 전송돼요."
private const val ENTER_DIRECTLY = "직접 등록"
private const val NEXT = "다음으로"
private const val EDIT_DESCRIPTION = "수정"
private const val START_PREFIX = "복용 시작:"
private const val TIMES_PREFIX = "1일"
private const val TIMES_SUFFIX = "회"
private const val DAYS_SUFFIX = "일분"
private const val AMOUNT_SEPARATOR = " / "

// 임시 - 화면정의서에 이유 문구 없음, 문구 확정되면 교체
private const val NO_NAME_REASON = "약 이름을 먼저 적어 주세요"
private const val NO_BUNDLE_REASON = "약봉투를 하나 이상 등록해 주세요"

private val BorderWidth = 1.dp
private const val LARGE_FONT_SCALE = 2f

private val PreviewBundle =
    MedicationBundle(
        id = "cold",
        name = "감기약",
        startDate = LocalDate(2026, 12, 6),
        isNotificationEnabled = true,
        medications =
            listOf(
                Medication(
                    id = "a",
                    name = "가상약A정",
                    dose = "1정",
                    timeSlots = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.LUNCH, MedicationTimeSlot.DINNER),
                    timing = MedicationTiming.AFTER_MEAL,
                    days = 7,
                ),
            ),
    )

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
        MedicationRegisterUiState(bundleName = "혈압약", savedBundles = listOf(PreviewBundle)),
    )
}
