package com.itdam.app.data.local

import com.itdam.app.core.auth.InMemorySecureStorage
import com.itdam.app.core.network.AppJson
import com.itdam.app.domain.model.BloodSugarTiming
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.MedicationBundleDraft
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationChange
import com.itdam.app.domain.model.MedicationField
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitMemoDraft
import com.itdam.app.domain.model.VisitMemoInput
import com.itdam.app.domain.model.VisitMemoNote
import com.itdam.app.domain.model.VisitSummaryDraft
import com.itdam.app.domain.model.VisitSummaryInput
import com.itdam.app.domain.model.VitalsDraft
import com.itdam.app.domain.rule.MedicationDraft
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 약과 진료 내용은 모두 가상 값 */
class SecureInputDraftRepositoryTest {
    private val storage = InMemorySecureStorage()
    private var accountId: String? = "1"
    private val repository = newRepository()

    /** 앱을 새로 켠 것처럼 메모리 없이 기기에 남은 값만 보는 저장소 */
    private fun newRepository() = SecureInputDraftRepository(storage = storage, accountIdProvider = { accountId }, json = AppJson)

    @Test
    fun everyInput_survivesRestart() =
        runTest {
            val drafts = listOf(memo("1"), summary, medication)
            drafts.forEach { repository.saveDraft(it) }

            val restarted = newRepository()

            assertEquals(drafts, drafts.map { restarted.getDraft(it.key) })
        }

    @Test
    fun memo_isKeptPerVisit() =
        runTest {
            repository.saveDraft(memo("1"))
            repository.saveDraft(memo("2"))
            val edited = memo("1").let { it.copy(input = it.input.copy(questions = listOf("고친 질문"))) }
            repository.saveDraft(edited)

            repository.deleteDraft(InputDraftKey.Memo("2"))

            assertEquals(edited, repository.getDraft(InputDraftKey.Memo("1")))
            assertNull(repository.getDraft(InputDraftKey.Memo("2")))
        }

    @Test
    fun home_asksOnlyLastWrittenOnce() =
        runTest {
            repository.saveDraft(memo("1"))
            repository.saveDraft(medication)
            assertEquals(medication, repository.getDraftToAsk())

            repository.markAsked(medication.key)
            repository.saveDraft(medication)
            // 물은 뒤 고치지 않았으면 앱을 다시 켜도, 앞서 쓰던 것이 있어도 묻지 않음
            assertNull(newRepository().getDraftToAsk())

            val edited = medication.copy(bundleName = "고친 이름")
            repository.saveDraft(edited)
            assertEquals(edited, repository.getDraftToAsk())
        }

    @Test
    fun otherAccount_neverSeesDrafts() =
        runTest {
            repository.saveDraft(medication)

            accountId = null
            assertNull(repository.getDraft(medication.key))
            accountId = "1"
            assertEquals(medication, repository.getDraft(medication.key))

            accountId = "2"
            assertNull(newRepository().getDraft(medication.key))
            assertTrue(storage.values.isEmpty())
        }

    @Test
    fun deleteAll_leavesNothingOnDevice() =
        runTest {
            repository.saveDraft(memo("1"))
            // 로그아웃하면 토큰을 먼저 지우므로 계정이 없어도 지워야 함
            accountId = null

            newRepository().deleteAll()

            assertTrue(storage.values.isEmpty())
        }

    @Test
    fun unreadableDrafts_areIgnored() =
        runTest {
            storage.values[SecureInputDraftRepository.DRAFTS_KEY] = "읽을 수 없는 값"

            assertNull(repository.getDraftToAsk())
            repository.saveDraft(medication)
            assertEquals(medication, newRepository().getDraft(medication.key))
        }

    private fun memo(visitId: String) =
        VisitMemoDraft(
            visitId = visitId,
            input =
                VisitMemoInput(
                    questions = listOf("가상 질문", ""),
                    notes = listOf(VisitMemoNote("가상 메모", writtenAt = LocalDateTime(2026, 11, 20, 9, 30)), VisitMemoNote("새 메모")),
                    vitals = VitalsDraft(systolicText = "120"),
                ),
            loaded = VisitMemoInput(questions = listOf(""), notes = listOf(VisitMemoNote("")), vitals = VitalsDraft()),
        )

    private val summaryInput =
        VisitSummaryInput(
            vitals = VitalsDraft(bloodSugarText = "110", bloodSugarTiming = BloodSugarTiming.FASTING),
            heardExplanation = "가상 설명",
            medicationChange = MedicationChange.CHANGED,
            nextVisit = NextVisitAnswer.SCHEDULED,
            nextVisitDate = LocalDate(2026, 12, 20),
            nextVisitTime = LocalTime(14, 30),
            nextVisitPrepNote = "가상 준비사항",
        )

    private val summary =
        VisitSummaryDraft(visitId = "1", input = summaryInput, loaded = summaryInput.copy(heardExplanation = "", medicationChange = null))

    private val medication =
        MedicationBundleDraft(
            bundleName = "가상 묶음",
            startDate = LocalDate(2026, 11, 20),
            isNotificationEnabled = null,
            medications =
                listOf(
                    MedicationDraft(
                        name = "가상약A정",
                        dose = "1정",
                        timeSlots = setOf(MedicationTimeSlot.MORNING),
                        timing = MedicationTiming.AFTER_MEAL,
                        needsCheck = setOf(MedicationField.DAYS),
                    ),
                ),
            unconfirmedInput =
                MedicationBundleInput(
                    name = "가상 묶음",
                    startDate = LocalDate(2026, 11, 20),
                    isNotificationEnabled = false,
                    medications = emptyList(),
                ),
        )
}
