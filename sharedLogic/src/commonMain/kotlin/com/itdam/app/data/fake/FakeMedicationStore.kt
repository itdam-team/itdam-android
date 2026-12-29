package com.itdam.app.data.fake

import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.rule.asksMedicationNotification
import com.itdam.app.domain.rule.medicationEndDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * mock 저장소들이 함께 보는 약 묶음, 등록하거나 고치고 지운 묶음이 홈과 복약 기록의 체크에도 바로 반영됨
 * 묶음을 등록하면 어느 화면에서 등록했든 문진의 지금 먹는 약 답도 [있어요]로 바뀜
 * 처음 쓸 때의 오늘을 기준으로 가상 묶음 세 개로 시작
 * 묶음 이름은 화면정의서 02-01 그림의 예시 값, 약 이름은 실제 약이 아닌 가상 이름
 */
public class FakeMedicationStore(
    private val timeProvider: TimeProvider,
) : ResettableFakeData {
    /** 가상 묶음과 가상 체크를 만드는 기준 날짜 */
    internal val seedDate: LocalDate by lazy { timeProvider.today() }

    private val stored: MutableList<StoredBundle> by lazy { sampleBundles(seedDate).map { StoredBundle(it) }.toMutableList() }
    private var nextId = 1

    /** 문진의 지금 먹는 약 답, 처음부터 있는 가상 묶음은 답에 반영하지 않음 */
    internal var currentMedicationAnswer: PresenceAnswer = PresenceAnswer.UNANSWERED

    /** 지우지 않은 묶음, 등록한 순서 */
    internal val bundles: List<MedicationBundle>
        get() = stored.mapNotNull { it.current }

    /** [date]에 먹던 묶음, 고치거나 지운 묶음은 그 전 날짜에는 고치기 전 내용으로 나옴 */
    internal fun bundlesOn(date: LocalDate): List<MedicationBundle> = stored.mapNotNull { it.on(date) }.filter { date >= it.startDate }

    internal fun find(bundleId: String): MedicationBundle? = bundles.find { it.id == bundleId }

    internal fun create(input: MedicationBundleInput): MedicationBundle {
        val bundle = input.toBundle(id = "$CREATED_BUNDLE_ID_PREFIX${nextId++}")
        stored += StoredBundle(bundle)
        currentMedicationAnswer = PresenceAnswer.YES
        return bundle
    }

    /** 묶음 전체 수정, 없는 묶음이면 null */
    internal fun update(
        bundleId: String,
        input: MedicationBundleInput,
    ): MedicationBundle? = replace(bundleId) { input.toBundle(id = bundleId) }

    /** 약 하나만 수정, 없는 약이면 null */
    internal fun updateMedication(
        medicationId: String,
        input: MedicationInput,
    ): Medication? {
        val bundle = bundles.find { bundle -> bundle.medications.any { it.id == medicationId } } ?: return null
        val updated = input.copy(id = medicationId).toMedication()
        replace(bundle.id) {
            val medications = bundle.medications.map { if (it.id == medicationId) updated else it }
            bundle.copy(
                medications = medications,
                isNotificationEnabled = bundle.isNotificationEnabled && medications.any { !it.isAsNeeded },
            )
        }
        return updated
    }

    internal fun delete(bundleId: String) {
        val index = indexOfCurrent(bundleId)
        if (index >= 0) stored[index] = stored[index].closedOn(timeProvider.today())
    }

    /** 등록한 묶음을 모두 지우고 지금 먹는 약 답을 [없어요]로 바꿈 */
    internal fun clearBundles() {
        bundles.forEach { delete(it.id) }
        currentMedicationAnswer = PresenceAnswer.NO
    }

    override fun reset() {
        stored.clear()
        stored += sampleBundles(seedDate).map { StoredBundle(it) }
        currentMedicationAnswer = PresenceAnswer.UNANSWERED
    }

    private fun replace(
        bundleId: String,
        change: () -> MedicationBundle,
    ): MedicationBundle? {
        val index = indexOfCurrent(bundleId)
        if (index < 0) return null
        val changed = change()
        stored[index] = stored[index].changedOn(timeProvider.today(), changed)
        return changed
    }

    private fun indexOfCurrent(bundleId: String): Int = stored.indexOfFirst { it.current?.id == bundleId }

    private fun MedicationBundleInput.toBundle(id: String): MedicationBundle =
        MedicationBundle(
            id = id,
            name = name,
            startDate = startDate,
            // 필요할 때 먹는 약만 든 묶음은 알림을 보내지 않음
            isNotificationEnabled = isNotificationEnabled && asksMedicationNotification(medications),
            medications = medications.map { it.toMedication() },
        )

    private fun MedicationInput.toMedication(): Medication =
        Medication(
            id = id ?: "$CREATED_MEDICATION_ID_PREFIX${nextId++}",
            name = name,
            dose = dose,
            timeSlots = timeSlots,
            timing = timing,
            days = days,
            storage = storage,
            caution = caution,
            drugCode = drugCode,
            imageUrl = imageUrl,
        )
}

/**
 * 저장한 묶음 하나의 지금 내용과 지난 내용
 * 고치거나 지우면 오늘부터 적용하고, 어제까지는 [past]의 내용으로 기록을 보여 줌
 *
 * @param current 지금 내용, 지웠으면 null
 * @param past 고치거나 지우기 전 내용과 그 내용이 끝난 날(그날부터 다음 내용), 오래된 것부터
 */
private data class StoredBundle(
    val current: MedicationBundle?,
    val past: List<PastBundle> = emptyList(),
) {
    fun on(date: LocalDate): MedicationBundle? = past.firstOrNull { date < it.endedOn }?.bundle ?: current

    fun closedOn(today: LocalDate): StoredBundle = StoredBundle(current = null, past = pastUntil(today))

    // 먹기 시작한 날은 바로잡은 값이라 지난 내용에도 반영
    fun changedOn(
        today: LocalDate,
        changed: MedicationBundle,
    ): StoredBundle =
        StoredBundle(
            current = changed,
            past = pastUntil(today).map { it.copy(bundle = it.bundle.copy(startDate = changed.startDate)) },
        )

    // 같은 날 여러 번 고치면 그날 처음 고치기 전의 내용만 남김
    private fun pastUntil(today: LocalDate): List<PastBundle> =
        if (current == null || past.lastOrNull()?.endedOn == today) past else past + PastBundle(current, endedOn = today)
}

private data class PastBundle(
    val bundle: MedicationBundle,
    val endedOn: LocalDate,
)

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
