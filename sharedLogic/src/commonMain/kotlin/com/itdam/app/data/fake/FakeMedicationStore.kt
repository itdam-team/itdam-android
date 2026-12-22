package com.itdam.app.data.fake

import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.rule.asksMedicationNotification
import com.itdam.app.domain.rule.medicationEndDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * mock 저장소들이 함께 보는 약 묶음, 등록하거나 지운 묶음이 홈과 복약 기록의 체크에도 바로 반영됨
 * 처음 쓸 때의 오늘을 기준으로 가상 묶음 세 개로 시작
 * 묶음 이름은 화면정의서 02-01 그림의 예시 값, 약 이름은 실제 약이 아닌 가상 이름
 * 임시 - 약 묶음 · 복약 API 배포되면 실제 저장소로 교체
 */
public class FakeMedicationStore(
    private val timeProvider: TimeProvider,
) {
    /** 가상 묶음과 가상 체크를 만드는 기준 날짜 */
    internal val seedDate: LocalDate by lazy { timeProvider.today() }

    private val stored: MutableList<StoredBundle> by lazy { sampleBundles(seedDate).map { StoredBundle(it) }.toMutableList() }
    private var nextId = 1

    /** 지우지 않은 묶음, 등록한 순서 */
    internal val bundles: List<MedicationBundle>
        get() = stored.filter { it.deletedOn == null }.map { it.bundle }

    /** [date]에 먹던 묶음, 지운 묶음은 지운 날부터 빠지고 그 전 날짜에는 그대로 나옴 */
    internal fun bundlesOn(date: LocalDate): List<MedicationBundle> =
        stored
            .filter { date >= it.bundle.startDate && (it.deletedOn == null || date < it.deletedOn) }
            .map { it.bundle }

    internal fun create(input: MedicationBundleInput): MedicationBundle {
        val bundle =
            MedicationBundle(
                id = "$CREATED_BUNDLE_ID_PREFIX${nextId++}",
                name = input.name,
                startDate = input.startDate,
                // 필요할 때 먹는 약만 든 묶음은 알림을 보내지 않음
                isNotificationEnabled = input.isNotificationEnabled && asksMedicationNotification(input.medications),
                medications =
                    input.medications.map { medication ->
                        Medication(
                            id = "$CREATED_MEDICATION_ID_PREFIX${nextId++}",
                            name = medication.name,
                            dose = medication.dose,
                            timeSlots = medication.timeSlots,
                            timing = medication.timing,
                            days = medication.days,
                            storage = medication.storage,
                            caution = medication.caution,
                        )
                    },
            )
        stored += StoredBundle(bundle)
        return bundle
    }

    internal fun delete(bundleId: String) {
        val index = stored.indexOfFirst { it.bundle.id == bundleId && it.deletedOn == null }
        if (index >= 0) stored[index] = stored[index].copy(deletedOn = timeProvider.today())
    }

    /** 저장한 묶음과 지운 날, 지난 날짜의 기록을 남기려고 지워도 목록에 둠 */
    private data class StoredBundle(
        val bundle: MedicationBundle,
        val deletedOn: LocalDate? = null,
    )
}

/** [date]에 매일 먹는 약인지, 끝나는 날이 지났거나 필요할 때 먹는 약이면 거짓 */
internal fun MedicationBundle.isDailyOn(
    medication: Medication,
    date: LocalDate,
): Boolean = !medication.isAsNeeded && medication.days.let { days -> days == null || date <= medicationEndDate(startDate, days) }

private fun sampleBundles(today: LocalDate): List<MedicationBundle> {
    val threeTimes = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.LUNCH, MedicationTimeSlot.DINNER)
    val morning = setOf(MedicationTimeSlot.MORNING)
    val asNeeded = setOf(MedicationTimeSlot.AS_NEEDED)
    return listOf(
        MedicationBundle(
            id = "sample-bundle-1",
            name = "감기약",
            startDate = today.minus(COLD_STARTED_DAYS_AGO, DateTimeUnit.DAY),
            isNotificationEnabled = true,
            medications =
                listOf(
                    Medication("cold-a", "가상약A정", ONE_TABLET, threeTimes, MedicationTiming.BEFORE_MEAL, days = COLD_DAYS),
                    Medication("cold-b", "가상약B정", ONE_TABLET, threeTimes, MedicationTiming.BEFORE_MEAL, days = COLD_DAYS),
                ),
        ),
        MedicationBundle(
            id = "sample-bundle-2",
            name = "고혈압약",
            startDate = today.minus(BLOOD_PRESSURE_STARTED_DAYS_AGO, DateTimeUnit.DAY),
            isNotificationEnabled = true,
            medications =
                listOf(
                    Medication("bp-c", "가상약C정", ONE_TABLET, morning, MedicationTiming.AFTER_MEAL),
                    Medication("bp-d", "가상약D정", ONE_TABLET, morning, MedicationTiming.AFTER_MEAL),
                    Medication("bp-fever", "예시해열정", ONE_TABLET, asNeeded, MedicationTiming.AFTER_MEAL),
                ),
        ),
        MedicationBundle(
            id = "sample-bundle-3",
            name = "상비약",
            startDate = today.minus(SPARE_STARTED_DAYS_AGO, DateTimeUnit.DAY),
            isNotificationEnabled = false,
            medications = listOf(Medication("spare-pain", "예시진통정", ONE_TABLET, asNeeded, MedicationTiming.ANY_TIME)),
        ),
    )
}

internal const val CREATED_BUNDLE_ID_PREFIX = "created-bundle-"
private const val CREATED_MEDICATION_ID_PREFIX = "created-medication-"
private const val ONE_TABLET = "1정"
private const val COLD_STARTED_DAYS_AGO = 3
private const val COLD_DAYS = 7
private const val BLOOD_PRESSURE_STARTED_DAYS_AGO = 30
private const val SPARE_STARTED_DAYS_AGO = 10
