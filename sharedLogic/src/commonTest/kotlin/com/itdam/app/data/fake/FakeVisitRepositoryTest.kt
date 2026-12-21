package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.BloodPressure
import com.itdam.app.domain.model.BloodSugar
import com.itdam.app.domain.model.VisitCardStatus
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitMemoNote
import com.itdam.app.domain.model.VisitSchedule
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

class FakeVisitRepositoryTest {
    // 앱 기준 시간대로 2026-11-20 10:00
    private val repository = FakeVisitRepository(FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z")))
    private val today = LocalDate(year = 2026, month = 11, day = 20)

    @Test
    fun startsWithTwoSampleVisits() =
        runTest {
            val cards = repository.getUpcomingVisitCards().getOrNull().orEmpty()

            assertEquals(listOf("예시내과", "예시안과"), cards.map { it.hospitalName })
            assertEquals(listOf(VisitCardStatus.AFTER_MEMO, VisitCardStatus.BEFORE_MEMO), cards.map { it.status })
        }

    @Test
    fun allVisitCards_includePastVisitsAsCompleted() =
        runTest {
            val cards = repository.getAllVisitCards().getOrNull().orEmpty()

            val past = cards.filter { it.status == VisitCardStatus.COMPLETED }
            assertEquals(listOf(LocalDate(2026, 9, 27), LocalDate(2026, 10, 25)), past.map { it.date })
            assertEquals(listOf(false, true), past.map { it.hasSummary })
            assertEquals(4, cards.size)
        }

    @Test
    fun create_addsCardInDateOrder() =
        runTest {
            val id = repository.createVisitSchedule(VisitSchedule(hospitalText = "예시정형외과", date = today)).getOrNull()

            val cards = repository.getUpcomingVisitCards().getOrNull().orEmpty()
            assertEquals(id, cards.first().id)
            assertEquals(VisitCardStatus.VISIT_DAY, cards.first().status)
            assertNull(cards.first().time)
        }

    @Test
    fun create_savesNormalizedSchedule() =
        runTest {
            val id =
                repository
                    .createVisitSchedule(
                        VisitSchedule(
                            hospitalText = " 예시내과 ",
                            date = today,
                            disease = VisitDisease.HYPERTENSION,
                            customDiseaseName = "위염",
                            prepNote = " ",
                        ),
                    ).getOrNull()!!

            val saved = repository.getVisitSchedule(id).getOrNull()!!
            assertEquals("예시내과", saved.hospitalText)
            assertNull(saved.customDiseaseName)
            assertNull(saved.prepNote)
        }

    @Test
    fun update_changesCardAndSchedule() =
        runTest {
            val id = repository.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = today)).getOrNull()!!
            val changed = VisitSchedule(hospitalText = "예시피부과", date = LATER_DATE, time = LocalTime(hour = 9, minute = 30))

            assertEquals(ApiResult.Success(Unit), repository.updateVisitSchedule(id, changed))

            assertEquals(changed, repository.getVisitSchedule(id).getOrNull())
            val card =
                repository
                    .getUpcomingVisitCards()
                    .getOrNull()
                    .orEmpty()
                    .single { it.id == id }
            assertEquals("예시피부과", card.hospitalName)
            assertEquals(VisitCardStatus.BEFORE_MEMO, card.status)
        }

    @Test
    fun delete_removesCard() =
        runTest {
            val id = repository.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = today)).getOrNull()!!

            assertEquals(ApiResult.Success(Unit), repository.deleteVisitSchedule(id))

            assertEquals(
                2,
                repository
                    .getUpcomingVisitCards()
                    .getOrNull()
                    .orEmpty()
                    .size,
            )
            assertIs<ApiResult.UnknownError>(repository.getVisitSchedule(id))
        }

    @Test
    fun unknownId_returnsError() =
        runTest {
            assertIs<ApiResult.UnknownError>(repository.getVisitSchedule("없는 id"))
            assertIs<ApiResult.UnknownError>(
                repository.updateVisitSchedule("없는 id", VisitSchedule(hospitalText = "예시내과", date = today)),
            )
            assertIs<ApiResult.UnknownError>(repository.deleteVisitSchedule("없는 id"))
        }

    @Test
    fun visitDays_includesCreatedSchedule() =
        runTest {
            repository.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = today))

            assertEquals(setOf(today), repository.getVisitDays(from = today, to = today).getOrNull())
        }

    @Test
    fun sampleVisit_startsWithExampleMemo() =
        runTest {
            val memo = repository.getVisitMemo("sample-visit-1").getOrNull()!!

            assertEquals(listOf("여기 아픈데 괜찮은 건가요?", "혈압약은 계속 먹나요?"), memo.questions)
            assertEquals(listOf(VisitMemoNote("약 먹고 머리 아팠음", LocalDateTime(2026, 11, 19, 16, 32))), memo.notes)
        }

    @Test
    fun saveMemo_stampsOnlyNewNotesAndKeepsMatchingVitals() =
        runTest {
            val id =
                repository
                    .createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = LATER_DATE, disease = VisitDisease.HYPERTENSION))
                    .getOrNull()!!
            val earlier = LocalDateTime(2026, 11, 18, 9, 0)
            val memo =
                VisitMemo(
                    questions = listOf(" 질문 ", ""),
                    notes = listOf(VisitMemoNote("앞서 적은 메모", earlier), VisitMemoNote("새 메모")),
                    bloodPressure = BloodPressure(systolic = 128, diastolic = 78),
                    bloodSugar = BloodSugar(value = 110),
                )

            assertEquals(ApiResult.Success(Unit), repository.saveVisitMemo(id, memo))

            val saved = repository.getVisitMemo(id).getOrNull()!!
            assertEquals(listOf("질문"), saved.questions)
            assertEquals(listOf(earlier, LocalDateTime(2026, 11, 20, 10, 0)), saved.notes.map { it.writtenAt })
            assertEquals(BloodPressure(systolic = 128, diastolic = 78), saved.bloodPressure)
            assertNull(saved.bloodSugar)
            assertEquals(VisitCardStatus.AFTER_MEMO, cardOf(id).status)
        }

    @Test
    fun saveOnlyVitals_movesCardToAfterMemo() =
        runTest {
            val id =
                repository
                    .createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = LATER_DATE, disease = VisitDisease.HYPERTENSION))
                    .getOrNull()!!
            assertEquals(VisitCardStatus.BEFORE_MEMO, cardOf(id).status)

            repository.saveVisitMemo(id, VisitMemo(bloodPressure = BloodPressure(systolic = 128, diastolic = 78)))

            assertEquals(VisitCardStatus.AFTER_MEMO, cardOf(id).status)
        }

    @Test
    fun saveEmptyMemo_returnsCardToBeforeMemo() =
        runTest {
            assertEquals(ApiResult.Success(Unit), repository.saveVisitMemo("sample-visit-1", VisitMemo()))

            assertEquals(VisitCardStatus.BEFORE_MEMO, cardOf("sample-visit-1").status)
        }

    @Test
    fun startVisit_onlyForTodayVisit() =
        runTest {
            val todayId = repository.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = today)).getOrNull()!!

            assertEquals(ApiResult.Success(Unit), repository.startVisit(todayId))

            assertEquals(VisitCardStatus.VISIT_STARTED, cardOf(todayId).status)
            assertIs<ApiResult.UnknownError>(repository.startVisit("sample-visit-1"))
            assertEquals(VisitCardStatus.AFTER_MEMO, cardOf("sample-visit-1").status)
        }

    private suspend fun cardOf(id: String) =
        repository
            .getUpcomingVisitCards()
            .getOrNull()
            .orEmpty()
            .single { it.id == id }

    private companion object {
        val LATER_DATE = LocalDate(year = 2026, month = 12, day = 1)
    }
}
