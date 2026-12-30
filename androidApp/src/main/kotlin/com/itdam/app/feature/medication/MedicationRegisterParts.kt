package com.itdam.app.feature.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.rule.summary
import com.itdam.app.feature.home.monthDayText
import kotlinx.datetime.LocalDate

/**
 * 약봉투를 새로 등록하는 묶음 이름 칸과 사진 · 직접 등록 버튼, 04-04와 01-12에서 함께 씀
 * [canRegister]가 거짓이면 버튼을 끄고 이름을 먼저 적으라는 이유 한 줄 표시, [isSaving]이면 이유 없이 버튼만 끔
 * [showsCapture]가 거짓이면 사진 버튼과 사진 전송 안내 없이 직접 등록만 둠
 */
@Composable
internal fun MedicationRegisterFields(
    bundleName: String,
    canRegister: Boolean,
    onBundleNameChange: (String) -> Unit,
    onCapture: () -> Unit,
    onEnterDirectly: () -> Unit,
    modifier: Modifier = Modifier,
    isSaving: Boolean = false,
    showsCapture: Boolean = SHOWS_ENVELOPE_CAPTURE,
) {
    val buttonsEnabled = canRegister && !isSaving
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
        ItdamTextField(
            value = bundleName,
            onValueChange = onBundleNameChange,
            label = BUNDLE_NAME_LABEL,
            placeholder = BUNDLE_NAME_PLACEHOLDER,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!canRegister) {
            Text(text = NO_NAME_REASON, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
        }
        if (showsCapture) {
            MedicationAddButton(text = CAPTURE, onClick = onCapture, enabled = buttonsEnabled, icon = MedicationAddIcon.Pill)
            // 사진이 휴대폰 밖으로 나가는 것을 누르기 전에 알 수 있도록 버튼과 함께 항상 보임
            Text(text = PHOTO_NOTICE, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
        }
        MedicationAddButton(text = ENTER_DIRECTLY, onClick = onEnterDirectly, enabled = buttonsEnabled)
    }
}

/**
 * 저장한 약봉투 카드, 이름 옆 칩은 먹기 시작한 날과 모든 약이 같을 때의 횟수 · 일수, 아래 칩은 든 약의 용법과 시간대
 * 든 약이 모두 끝나 [isEnded]면 아래 칩 맨 앞에 "끝난 약" 표시
 */
@Composable
internal fun MedicationBundleCard(
    bundle: MedicationBundle,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    isEnded: Boolean = false,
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
        InfoTags(
            tags = listOfNotNull(ENDED_TEXT.takeIf { isEnded }) + summary.timings.map { it.text() } + summary.timeSlots.map { it.text() },
        )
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

// 임시 - 약봉투 글자 읽기 API가 연결되면 참으로 교체, 그 전에는 사진을 찍어도 가상의 약이 채워짐
// 참으로 바꿀 때 AndroidManifest에 카메라 권한(CAMERA)과 필수가 아닌 카메라 기능 선언(android.hardware.camera)도 함께 추가
private const val SHOWS_ENVELOPE_CAPTURE = false

private const val CAPTURE = "약봉투 사진으로 등록하기"
private const val PHOTO_NOTICE = "사진은 글자를 읽기 위해 잇담 서버로 전송돼요."
private const val ENTER_DIRECTLY = "직접 등록"
private const val EDIT_DESCRIPTION = "수정"
private const val START_PREFIX = "복용 시작:"
private const val TIMES_PREFIX = "1일"
private const val TIMES_SUFFIX = "회"
private const val DAYS_SUFFIX = "일분"
private const val AMOUNT_SEPARATOR = " / "

// 임시 - 화면정의서에 이유 문구 없음, 문구 확정되면 교체
private const val NO_NAME_REASON = "약 이름을 먼저 적어 주세요"

private val BorderWidth = 1.dp

/** 미리보기에 쓰는 가상 약봉투 */
internal val PreviewMedicationBundle =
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

@ComponentPreviews
@Composable
private fun MedicationRegisterPartsPreview() {
    ComponentPreviewSurface {
        MedicationRegisterFields(
            bundleName = "",
            canRegister = false,
            onBundleNameChange = {},
            onCapture = {},
            onEnterDirectly = {},
        )
        MedicationRegisterFields(
            bundleName = PreviewMedicationBundle.name,
            canRegister = true,
            onBundleNameChange = {},
            onCapture = {},
            onEnterDirectly = {},
            showsCapture = true,
        )
        MedicationBundleCard(bundle = PreviewMedicationBundle, onEdit = {})
        MedicationBundleCard(bundle = PreviewMedicationBundle, onEdit = {}, isEnded = true)
    }
}
