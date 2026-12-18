package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.VisitCardStatus
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSchedule
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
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
            assertEquals(listOf(VisitCardStatus.BEFORE_MEMO, VisitCardStatus.BEFORE_MEMO), cards.map { it.status })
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

    private companion object {
        val LATER_DATE = LocalDate(year = 2026, month = 12, day = 1)
    }
}
