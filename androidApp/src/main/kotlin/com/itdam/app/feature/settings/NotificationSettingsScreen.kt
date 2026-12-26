package com.itdam.app.feature.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamSettingCard
import com.itdam.app.designsystem.component.ItdamSettingDivider
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamToggle
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.contentPressToggleable
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.NotificationSettings
import com.itdam.app.feature.medication.text
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import org.koin.compose.viewmodel.koinViewModel

/**
 * 06-03 알림 설정, 복약 알림과 진료 관련 알림을 켜고 끄는 대로 저장 (High fi 더보기/알림)
 * 휴대폰에서 이 앱의 알림이 꺼져 있으면 토글 위에 안내와 [설정 열기]를 두고, 설정에서 돌아오면 다시 확인
 * 저장 중에 나가면 저장이 취소될 수 있어 뒤로 가기에 반응하지 않음
 */
@Composable
internal fun NotificationSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificationSettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var isAllowedOnPhone by remember { mutableStateOf(context.areNotificationsAllowed()) }
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                NotificationSettingsEvent.SaveFailed -> scope.launch { toastHostState.showSaveFailedToast() }
            }
        }
    }
    LifecycleResumeEffect(context) {
        isAllowedOnPhone = context.areNotificationsAllowed()
        onPauseOrDispose {}
    }
    BackHandler(onBack = requestBack)

    NotificationSettingsScreen(
        uiState = uiState,
        isAllowedOnPhone = isAllowedOnPhone,
        actions =
            NotificationSettingsActions(
                onBack = requestBack,
                onRetry = viewModel::load,
                onOpenPhoneSettings = context::openNotificationSettings,
                onToggleMedication = viewModel::toggleMedication,
                onToggleVisit = viewModel::toggleVisit,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )
}

/** 06-03 화면에서 사용자가 누르는 일 묶음 */
private class NotificationSettingsActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onOpenPhoneSettings: () -> Unit,
    val onToggleMedication: () -> Unit,
    val onToggleVisit: () -> Unit,
)

@Composable
private fun NotificationSettingsScreen(
    uiState: NotificationSettingsUiState,
    isAllowedOnPhone: Boolean,
    actions: NotificationSettingsActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = actions.onBack) },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        val settings = uiState.settings
        when {
            uiState.loadState == LoadState.LoadFailed -> {
                ItdamLoadError(onRetry = actions.onRetry, modifier = contentModifier)
            }

            uiState.loadState == LoadState.Loading || settings == null -> {
                ItdamLoadingPlaceholder(modifier = contentModifier)
            }

            else -> {
                Column(
                    modifier = contentModifier.verticalScroll(rememberScrollState()).padding(ItdamTheme.spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
                ) {
                    if (!isAllowedOnPhone) PhoneSettingsGuide(onOpen = actions.onOpenPhoneSettings)
                    ItdamSettingCard {
                        NotificationToggleRow(
                            title = MEDICATION_TITLE,
                            descriptions = listOf(MEDICATION_DESCRIPTION, settings.medicationTimes.toText()),
                            checked = settings.isMedicationEnabled,
                            onToggle = actions.onToggleMedication,
                        )
                        ItdamSettingDivider()
                        NotificationToggleRow(
                            title = VISIT_TITLE,
                            descriptions = listOf(VISIT_DESCRIPTION),
                            checked = settings.isVisitEnabled,
                            onToggle = actions.onToggleVisit,
                        )
                    }
                }
            }
        }
    }
}

/** 휴대폰에서 알림이 꺼져 있을 때의 안내와 [설정 열기], High fi에 그림이 없어 토글과 같은 카드 모양으로 둠 */
@Composable
private fun PhoneSettingsGuide(onOpen: () -> Unit) {
    ItdamSettingCard {
        Column(
            modifier = Modifier.padding(vertical = ItdamTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        ) {
            Text(text = PHONE_SETTINGS_GUIDE, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textPrimary)
            ItdamButton(text = OPEN_PHONE_SETTINGS, onClick = onOpen, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** 이름과 토글, 그 아래 설명, 줄 전체를 누르면 켜고 끔 */
@Composable
private fun NotificationToggleRow(
    title: String,
    descriptions: List<String>,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .contentPressToggleable(
                    value = checked,
                    role = Role.Switch,
                    onValueChange = { onToggle() },
                    touchPadding = PaddingValues(vertical = ItdamTheme.spacing.lg),
                ),
        // High fi 제목 줄과 설명 사이 10을 md로 맞춤
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = ItdamTheme.typography.medium16,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            ItdamToggle(checked = checked, onCheckedChange = null)
        }
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
            descriptions.forEach { description ->
                // High fi 10.73을 가장 가까운 medium10으로 맞춤
                Text(text = description, style = ItdamTheme.typography.medium10, color = ItdamTheme.colors.textSecondary)
            }
        }
    }
}

private fun Context.areNotificationsAllowed(): Boolean = NotificationManagerCompat.from(this).areNotificationsEnabled()

private fun Context.openNotificationSettings() {
    startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
}

/** 예: "아침 08:00 · 점심 12:30 · 저녁 18:30 · 취침 전 22:00" */
private fun Map<MedicationTimeSlot, LocalTime>.toText(): String =
    MedicationTimeSlot.entries.mapNotNull { slot -> this[slot]?.let { "${slot.text()} ${it.toText()}" } }.joinToString(TIME_SEPARATOR)

private fun LocalTime.toText(): String = "${hour.toTwoDigits()}:${minute.toTwoDigits()}"

private fun Int.toTwoDigits(): String = toString().padStart(TWO_DIGITS, ZERO_PAD)

private const val TITLE = "알림"
private const val MEDICATION_TITLE = "복약 알림"
private const val MEDICATION_DESCRIPTION = "개인 맞춤형으로 정해진 시간에 복약 알림을 드려요"
private const val VISIT_TITLE = "진료 관련 알림"
private const val VISIT_DESCRIPTION = "진료 당일 알림 드려요"
private const val PHONE_SETTINGS_GUIDE = "휴대폰 설정에서 알림을 켜야 받을 수 있어요"
private const val OPEN_PHONE_SETTINGS = "설정 열기"
private const val TIME_SEPARATOR = " · "
private const val TWO_DIGITS = 2
private const val ZERO_PAD = '0'

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_MORNING_HOUR = 8
private const val PREVIEW_BEDTIME_HOUR = 22

private val PreviewUiState =
    NotificationSettingsUiState(
        loadState = LoadState.Loaded,
        settings =
            NotificationSettings(
                isMedicationEnabled = true,
                isVisitEnabled = false,
                medicationTimes =
                    mapOf(
                        MedicationTimeSlot.MORNING to LocalTime(hour = PREVIEW_MORNING_HOUR, minute = 0),
                        MedicationTimeSlot.BEDTIME to LocalTime(hour = PREVIEW_BEDTIME_HOUR, minute = 0),
                    ),
            ),
    )

@Composable
private fun NotificationSettingsPreviewContent(isAllowedOnPhone: Boolean) {
    ItdamTheme {
        NotificationSettingsScreen(
            uiState = PreviewUiState,
            isAllowedOnPhone = isAllowedOnPhone,
            actions = NotificationSettingsActions({}, {}, {}, {}, {}),
            toastHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview
@Composable
private fun NotificationSettingsScreenPreview() {
    NotificationSettingsPreviewContent(isAllowedOnPhone = true)
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun NotificationSettingsScreenLargeFontPreview() {
    NotificationSettingsPreviewContent(isAllowedOnPhone = false)
}
