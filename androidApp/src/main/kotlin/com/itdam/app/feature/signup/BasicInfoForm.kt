package com.itdam.app.feature.signup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.component.ItdamChipFlow
import com.itdam.app.designsystem.component.ItdamDateField
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.component.chipLabelSpacing
import com.itdam.app.designsystem.component.chipLineSpacing
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.RhType
import com.itdam.app.domain.rule.BasicInfoLimits
import com.itdam.app.domain.rule.limitedInput
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** 01-03 기본 정보 입력과 06-02 정보수정이 함께 쓰는 입력 값, 이름 · 생년월일 · 성별은 필수이고 혈액형은 비울 수 있음 */
internal data class BasicInfoForm(
    val name: String = "",
    val birthDate: LocalDate? = null,
    val gender: Gender? = null,
    val aboBloodType: AboBloodType? = null,
    val rhType: RhType? = null,
) {
    /** 저장할 값, 필수 칸이 비었으면 null (이름은 공백만이면 안 됨) */
    fun toBasicInfo(): BasicInfo? {
        if (name.isBlank() || birthDate == null || gender == null) return null
        return BasicInfo(name = name.trim(), birthDate = birthDate, gender = gender, aboBloodType = aboBloodType, rhType = rhType)
    }

    /** 이름 칸, 최대 글자 수를 넘는 글자는 넣지 않음 */
    fun withName(name: String): BasicInfoForm = copy(name = limitedInput(this.name, name, BasicInfoLimits.NAME_MAX_LENGTH))

    /** ABO 칩, 고른 칩을 다시 누르면 풀림 */
    fun withToggledAboBloodType(type: AboBloodType): BasicInfoForm = copy(aboBloodType = if (aboBloodType == type) null else type)

    /** Rh 칩, 고른 칩을 다시 누르면 풀림 (ABO 칩과 같게) */
    fun withToggledRhType(type: RhType): BasicInfoForm = copy(rhType = if (rhType == type) null else type)
}

/** 저장한 기본 정보로 채운 입력 값 */
internal fun BasicInfo.toForm(): BasicInfoForm =
    BasicInfoForm(name = name, birthDate = birthDate, gender = gender, aboBloodType = aboBloodType, rhType = rhType)

/**
 * "환자 정보" 제목과 이름 · 생년월일 · 성별 · 혈액형 칸, 생년월일 칸을 누르면 [onOpenCalendar]
 * 화면이 다시 그려지기 전에 입력이 잇달아 들어와도 앞 입력이 지워지지 않도록, [onChange]에는 최신 값에 적용할 변경만 넘김
 */
@Composable
internal fun BasicInfoFields(
    form: BasicInfoForm,
    onChange: (change: (BasicInfoForm) -> BasicInfoForm) -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl)) {
        Text(
            text = HEADER_TITLE,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        ItdamTextField(
            value = form.name,
            onValueChange = { name -> onChange { it.withName(name) } },
            label = NAME_LABEL,
            placeholder = NAME_PLACEHOLDER,
            modifier = Modifier.fillMaxWidth(),
        )
        ItdamDateField(
            value = form.birthDate?.toDisplayText(),
            placeholder = BIRTH_DATE_PLACEHOLDER,
            onClick = onOpenCalendar,
            label = BIRTH_DATE_LABEL,
            modifier = Modifier.fillMaxWidth(),
        )
        LabeledField(label = GENDER_LABEL) {
            ItdamChipFlow {
                Gender.entries.forEach { gender ->
                    ItdamChip(
                        text = gender.label,
                        selected = form.gender == gender,
                        role = Role.RadioButton,
                        onClick = { onChange { it.copy(gender = gender) } },
                    )
                }
            }
        }
        LabeledField(label = BLOOD_TYPE_LABEL) {
            // RH 줄과 ABO 줄 사이도 칩 줄 사이와 같게 붙임
            Column(verticalArrangement = Arrangement.spacedBy(chipLineSpacing())) {
                ItdamChipFlow {
                    RhType.entries.forEach { type ->
                        ItdamChip(
                            text = type.label,
                            selected = form.rhType == type,
                            role = Role.RadioButton,
                            onClick = { onChange { it.withToggledRhType(type) } },
                        )
                    }
                }
                ItdamChipFlow {
                    aboChipOrder.forEach { type ->
                        ItdamChip(
                            text = type.label,
                            selected = form.aboBloodType == type,
                            role = Role.RadioButton,
                            onClick = { onChange { it.withToggledAboBloodType(type) } },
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
    // High fi 이름표와 칩 사이 9를 디자인 시스템 sm으로 맞춤
    Column(verticalArrangement = Arrangement.spacedBy(chipLabelSpacing())) {
        Text(text = label, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textTertiary)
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

/** ABO 칩 순서, High fi대로 O형을 AB형 앞에 둠 */
private val aboChipOrder = listOf(AboBloodType.A, AboBloodType.B, AboBloodType.O, AboBloodType.AB)

private val AboBloodType.label: String
    get() =
        when (this) {
            AboBloodType.A -> "A형"
            AboBloodType.B -> "B형"
            AboBloodType.O -> "O형"
            AboBloodType.AB -> "AB형"
        }

// High fi 채운 화면의 "2000.00.00" 형식, 월 · 일은 두 자리로 채움
private fun LocalDate.toDisplayText(): String = "$year$DATE_SEPARATOR${month.number.toTwoDigits()}$DATE_SEPARATOR${day.toTwoDigits()}"

private fun Int.toTwoDigits(): String = toString().padStart(TWO_DIGITS, ZERO_PAD)

private const val HEADER_TITLE = "환자 정보"
private const val NAME_LABEL = "이름"
private const val NAME_PLACEHOLDER = "이름"
private const val BIRTH_DATE_LABEL = "생년월일"
private const val BIRTH_DATE_PLACEHOLDER = "날짜를 골라 주세요"
private const val GENDER_LABEL = "성별"
private const val BLOOD_TYPE_LABEL = "혈액형"
private const val DATE_SEPARATOR = "."
private const val TWO_DIGITS = 2
private const val ZERO_PAD = '0'

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_NAME = "홍길동"
private const val PREVIEW_BIRTH_YEAR = 1958
private const val PREVIEW_BIRTH_MONTH = 3
private const val PREVIEW_BIRTH_DAY = 2

/** Preview에서 쓰는 채워진 입력 값 */
internal val PreviewBasicInfoForm =
    BasicInfoForm(
        name = PREVIEW_NAME,
        birthDate = LocalDate(year = PREVIEW_BIRTH_YEAR, month = PREVIEW_BIRTH_MONTH, day = PREVIEW_BIRTH_DAY),
        gender = Gender.MALE,
        aboBloodType = AboBloodType.A,
        rhType = RhType.POSITIVE,
    )

@Composable
private fun BasicInfoFieldsPreviewContent() {
    ItdamTheme {
        BasicInfoFields(
            form = PreviewBasicInfoForm,
            onChange = {},
            onOpenCalendar = {},
            modifier = Modifier.background(ItdamTheme.colors.bgSurface).padding(ItdamTheme.spacing.xl),
        )
    }
}

@Preview
@Composable
private fun BasicInfoFieldsPreview() {
    BasicInfoFieldsPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun BasicInfoFieldsLargeFontPreview() {
    BasicInfoFieldsPreviewContent()
}
