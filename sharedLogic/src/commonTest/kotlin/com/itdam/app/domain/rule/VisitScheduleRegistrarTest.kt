package com.itdam.app.domain.rule

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.VisitRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class VisitScheduleRegistrarTest {
    private val saved = FakeVisitRepository(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z")))
    private val server = UnstableServer(saved)
    private val registrar = VisitScheduleRegistrar(server)

    // 앞뒤 공백은 저장할 때 지워지므로 견줄 때도 같은 일정으로 봄
    private val schedule =
        VisitSchedule(
            hospitalText = " 가상안과 ",
            date = LocalDate(2027, 1, 5),
            time = LocalTime(10, 30),
            disease = VisitDisease.OTHER,
            customDiseaseName = "가상병",
            prepNote = "공복",
        )

    /** 이 테스트에서 등록한 일정, 처음부터 있던 예시 진료는 뺌 */
    private suspend fun registered(): List<VisitSchedule> =
        saved
            .getUpcomingVisitCards()
            .getOrNull()!!
            .filter { it.hospitalName.startsWith("가상") }
            .map { saved.getVisitSchedule(it.id).getOrNull()!! }

    @Test
    fun savedAgainAfterLostResponse_keepsOneSchedule() =
        runTest {
            server.losesResponse = true
            assertIs<ApiResult.NetworkError>(registrar.register(schedule))

            server.losesResponse = false
            val id = assertIs<ApiResult.Success<String>>(registrar.register(schedule)).data

            assertEquals(listOf(schedule.normalized()), registered())
            assertEquals(ApiResult.Success(schedule.normalized()), saved.getVisitSchedule(id))
            // 내용이 같으면 고치지도 않음
            assertEquals(listOf("create", "list"), server.requests)
        }

    @Test
    fun editedAfterLostResponse_updatesSavedSchedule() =
        runTest {
            server.losesResponse = true
            registrar.register(schedule)

            server.losesResponse = false
            val edited = schedule.copy(hospitalText = "가상내과", date = LocalDate(2027, 1, 6))
            assertIs<ApiResult.Success<String>>(registrar.register(edited))

            assertEquals(listOf(edited.normalized()), registered())
        }

    @Test
    fun differentScheduleAtSameTime_isNotOverwritten() =
        runTest {
            val other = schedule.copy(prepNote = "다른 준비사항").normalized()
            saved.createVisitSchedule(other)
            server.isDown = true
            registrar.register(schedule)

            server.isDown = false
            registrar.register(schedule)

            assertEquals(setOf(other, schedule.normalized()), registered().toSet())
        }

    @Test
    fun whenPreviousAttemptCannotBeChecked_sendsNothing() =
        runTest {
            server.losesResponse = true
            repeat(3) { assertIs<ApiResult.NetworkError>(registrar.register(schedule)) }
            assertEquals(listOf("create", "list", "list"), server.requests)

            server.losesResponse = false
            registrar.register(schedule)
            assertEquals(1, registered().size)
        }

    @Test
    fun whenPreviousAttemptWasNotSaved_registersAgain() =
        runTest {
            server.isDown = true
            registrar.register(schedule)
            assertTrue(registered().isEmpty())

            server.isDown = false
            assertIs<ApiResult.Success<String>>(registrar.register(schedule))
            assertEquals(1, registered().size)
        }

    @Test
    fun whenSavedScheduleWasDeletedElsewhere_registersNewOne() =
        runTest {
            server.losesResponse = true
            registrar.register(schedule)
            server.losesResponse = false
            server.isDeletedBeforeUpdate = true

            val edited = schedule.copy(hospitalText = "가상내과")
            assertIs<ApiResult.Success<String>>(registrar.register(edited))

            assertEquals(listOf(edited.normalized()), registered())
        }

    @Test
    fun rejectedRegistration_isNotRemembered() =
        runTest {
            server.rejects = true
            registrar.register(schedule)
            server.rejects = false
            registrar.register(schedule)

            assertEquals(listOf("create", "create"), server.requests)
        }

    /** 저장은 했지만 응답을 전하지 못하거나([losesResponse]) 요청을 아예 받지 못하는([isDown]) 서버 */
    private class UnstableServer(
        private val saved: VisitRepository,
    ) : VisitRepository by saved {
        val requests = mutableListOf<String>()
        var losesResponse = false
        var isDown = false
        var isDeletedBeforeUpdate = false
        var rejects = false

        override suspend fun getUpcomingVisitCards(): ApiResult<List<VisitCard>> {
            requests += "list"
            return if (losesResponse || isDown) lost() else saved.getUpcomingVisitCards()
        }

        override suspend fun createVisitSchedule(schedule: VisitSchedule): ApiResult<String> {
            requests += "create"
            if (rejects) return ApiResult.ServerError(ApiError("PAST_DATE", ""), httpStatus = 400)
            if (isDown) return lost()
            val result = saved.createVisitSchedule(schedule)
            return if (losesResponse) lost() else result
        }

        override suspend fun updateVisitSchedule(
            visitId: String,
            schedule: VisitSchedule,
        ): ApiResult<Unit> {
            requests += "update"
            if (!isDeletedBeforeUpdate) return saved.updateVisitSchedule(visitId, schedule)
            saved.deleteVisitSchedule(visitId)
            return ApiResult.ServerError(ApiError(ApiError.NOT_FOUND, ""), httpStatus = 404)
        }

        private fun lost(): ApiResult<Nothing> = ApiResult.NetworkError(IllegalStateException())
    }
}
