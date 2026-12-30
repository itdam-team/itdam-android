package com.itdam.app.domain.rule

import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationCheckChange
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.model.TimeSlotMedications
import kotlinx.datetime.LocalDate

/** 필요할 때 먹는 약만 든 묶음인지, 이런 묶음은 시간대 구역들 맨 아래에 따로 표시 */
public val ScheduledBundle.isAsNeededOnly: Boolean
    get() = medications.isNotEmpty() && medications.all { it.isAsNeeded }

/**
 * 묶음 동그라미의 체크 기준이 되는 약, 매일 먹는 약만 셈
 * 필요할 때 먹는 약만 든 묶음은 기준이 비지 않도록 그 약들을 셈
 */
public val ScheduledBundle.checkBasis: List<ScheduledMedication>
    get() = if (isAsNeededOnly) medications else medications.filterNot { it.isAsNeeded }

/** 묶음 동그라미가 체크된 상태인지, 기준 약이 모두 체크돼야 체크되고 일부만이면 빈 상태 */
public val ScheduledBundle.isChecked: Boolean
    get() = checkBasis.isNotEmpty() && checkBasis.all { it.isChecked }

/** 시간대 동그라미가 체크된 상태인지, 그 시간대의 묶음 동그라미가 모두 체크돼야 체크됨 */
public val TimeSlotMedications.isChecked: Boolean
    get() = bundles.isNotEmpty() && bundles.all { it.isChecked }

/** 약 하나의 체크를 저장할 자리, [timeSlot]은 그 약을 누른 시간대 */
public fun ScheduledMedication.checkKey(
    timeSlot: MedicationTimeSlot,
    bundleId: String,
): MedicationCheckKey =
    MedicationCheckKey(timeSlot = if (isAsNeeded) MedicationTimeSlot.AS_NEEDED else timeSlot, bundleId = bundleId, medicationId = id)

/** 지난 날짜와 오늘의 체크만 고칠 수 있음, 앞으로의 날짜는 보기만 됨 */
public fun isCheckEditable(
    date: LocalDate,
    today: LocalDate,
): Boolean = date <= today

/** 그날 먹을 약이 있는지, 없는 날은 진행도 고리를 그리지 않아 체크하지 않은 날과 구분 */
public val DailyMedicationProgress.hasPlannedMedication: Boolean
    get() = plannedCount > 0

/** 진행도 고리를 채울 비율, 먹을 약이 없는 날은 0 */
public val DailyMedicationProgress.filledFraction: Float
    get() = if (plannedCount <= 0) 0f else checkedCount.coerceAtMost(plannedCount).toFloat() / plannedCount

/** 아직 저장하지 않은 [changes]를 누른 순서대로 반영한 체크와 진행도, 다른 날짜의 것은 반영하지 않음 */
public fun DailyMedicationChecks.withChanges(changes: List<MedicationCheckChange>): DailyMedicationChecks {
    val checkedByKey = changes.filter { it.date == date }.flatMap { change -> change.keys.map { it to change.checked } }.toMap()
    if (checkedByKey.isEmpty()) return this
    val changed = timeSlots.map { it.withChecks(checkedByKey) }
    val difference = changed.checkedDailyCount - timeSlots.checkedDailyCount
    return copy(timeSlots = changed, progress = progress.copy(checkedCount = progress.checkedCount + difference))
}

private fun TimeSlotMedications.withChecks(checkedByKey: Map<MedicationCheckKey, Boolean>): TimeSlotMedications =
    copy(
        bundles =
            bundles.map { bundle ->
                bundle.copy(
                    medications =
                        bundle.medications.map { it.copy(isChecked = checkedByKey[it.checkKey(timeSlot, bundle.id)] ?: it.isChecked) },
                )
            },
    )

private val List<TimeSlotMedications>.checkedDailyCount: Int
    get() = sumOf { slot -> slot.bundles.sumOf { bundle -> bundle.medications.count { !it.isAsNeeded && it.isChecked } } }

/** 02-03 필요할 때 먹는 약 확인 팝업 하나, 묶음 하나에 대한 질문 */
public data class AsNeededConfirmation(
    public val timeSlot: MedicationTimeSlot,
    public val bundleId: String,
    public val bundleName: String,
    public val dailyKeys: List<MedicationCheckKey>,
    public val asNeededMedications: List<ScheduledMedication>,
) {
    /** 팝업 답에 따라 먹음으로 저장할 약, 안 먹었으면 매일 먹는 약만 */
    public fun keysToCheck(answer: AsNeededAnswer): List<MedicationCheckKey> =
        when (answer) {
            AsNeededAnswer.NOT_TAKEN -> dailyKeys
            AsNeededAnswer.TAKEN -> dailyKeys + asNeededMedications.map { it.checkKey(timeSlot, bundleId) }
        }
}

/** 02-03 팝업의 답, 바깥을 눌러 닫으면 안 먹은 것으로 봄 */
public enum class AsNeededAnswer {
    TAKEN,
    NOT_TAKEN,
}

/**
 * 동그라미를 눌렀을 때 할 일
 * [keys]를 [checked]로 바로 저장하고, [confirmations]의 팝업을 차례로 띄움
 */
public data class CheckPlan(
    public val checked: Boolean,
    public val keys: List<MedicationCheckKey>,
    public val confirmations: List<AsNeededConfirmation>,
)

/**
 * 묶음 동그라미를 눌렀을 때 할 일
 * 체크된 묶음은 기준 약만 풀고 팝업 없음, 필요할 때 먹는 약 체크는 그대로 둠
 * 체크할 때 아직 체크하지 않은 필요할 때 먹는 약이 들어 있으면 저장하지 않고 02-03을 띄움
 */
public fun planBundleTap(
    timeSlot: MedicationTimeSlot,
    bundle: ScheduledBundle,
): CheckPlan {
    val basisKeys = bundle.checkBasis.map { it.checkKey(timeSlot, bundle.id) }
    if (bundle.isChecked) return CheckPlan(checked = false, keys = basisKeys, confirmations = emptyList())
    val confirmation = bundle.asNeededConfirmation(timeSlot)
    return if (confirmation == null) {
        CheckPlan(checked = true, keys = basisKeys, confirmations = emptyList())
    } else {
        CheckPlan(checked = true, keys = emptyList(), confirmations = listOf(confirmation))
    }
}

/**
 * 시간대 동그라미를 눌렀을 때 할 일
 * 체크된 시간대는 묶음마다 기준 약만 풀고 팝업 없음
 * 체크할 때 이미 체크된 묶음은 건너뛰고, 필요할 때 먹는 약이 없는 묶음은 바로 저장, 든 묶음은 묶음마다 02-03을 띄움
 */
public fun planTimeSlotTap(slot: TimeSlotMedications): CheckPlan {
    if (slot.isChecked) {
        return CheckPlan(
            checked = false,
            keys = slot.bundles.flatMap { bundle -> bundle.checkBasis.map { it.checkKey(slot.timeSlot, bundle.id) } },
            confirmations = emptyList(),
        )
    }
    val unchecked = slot.bundles.filterNot { it.isChecked }
    val confirmations = unchecked.mapNotNull { it.asNeededConfirmation(slot.timeSlot) }
    val confirmedIds = confirmations.map { it.bundleId }.toSet()
    return CheckPlan(
        checked = true,
        keys =
            unchecked
                .filterNot { it.id in confirmedIds }
                .flatMap { bundle -> bundle.checkBasis.map { it.checkKey(slot.timeSlot, bundle.id) } },
        confirmations = confirmations,
    )
}

// 필요할 때 먹는 약만 든 묶음과 그 약이 이미 모두 체크된 묶음은 팝업 없음
private fun ScheduledBundle.asNeededConfirmation(timeSlot: MedicationTimeSlot): AsNeededConfirmation? {
    if (isAsNeededOnly) return null
    val pending = medications.filter { it.isAsNeeded && !it.isChecked }
    if (pending.isEmpty()) return null
    return AsNeededConfirmation(
        timeSlot = timeSlot,
        bundleId = id,
        bundleName = name,
        dailyKeys = checkBasis.map { it.checkKey(timeSlot, id) },
        asNeededMedications = pending,
    )
}
