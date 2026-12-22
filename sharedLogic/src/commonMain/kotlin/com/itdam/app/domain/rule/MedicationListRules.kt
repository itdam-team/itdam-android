package com.itdam.app.domain.rule

import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import kotlinx.datetime.LocalDate

/**
 * 04-02 먹는 약 목록
 *
 * @param current 먹는 약이 하나라도 남은 약봉투, 등록한 순서이고 끝난 약은 그 안에서 맨 아래로 내림
 * @param ended 든 약이 모두 끝난 약봉투, 목록 맨 아래 "끝난 약"에 둠
 * @param medicationCount 끝난 약을 뺀 약의 수, 제목 옆 『n종류의 약』
 */
public data class MedicationList(
    public val current: List<MedicationBundle>,
    public val ended: List<MedicationBundle>,
    public val medicationCount: Int,
)

/** [startDate]부터 먹은 약이 [today]에 끝난 약인지, 끝나는 날 다음 날부터 참이고 계속 먹거나 필요할 때 먹는 약은 끝나지 않음 */
public fun Medication.isEndedOn(
    today: LocalDate,
    startDate: LocalDate,
): Boolean = !isAsNeeded && days.let { days -> days != null && today > medicationEndDate(startDate, days) }

/** 등록한 약봉투를 먹는 약과 끝난 약으로 나눔 */
public fun medicationList(
    bundles: List<MedicationBundle>,
    today: LocalDate,
): MedicationList {
    val (ended, current) =
        bundles.partition { bundle ->
            bundle.medications.isNotEmpty() && bundle.medications.all { it.isEndedOn(today, bundle.startDate) }
        }
    return MedicationList(
        current =
            current.map { bundle ->
                bundle.copy(medications = bundle.medications.sortedBy { it.isEndedOn(today, bundle.startDate) })
            },
        ended = ended,
        medicationCount = current.sumOf { bundle -> bundle.medications.count { !it.isEndedOn(today, bundle.startDate) } },
    )
}
