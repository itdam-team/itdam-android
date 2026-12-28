package com.itdam.app.feature.medication

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationCheckChange
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.repository.MedicationCheckRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class MedicationCheckSaverTest {
    private val date = LocalDate(2026, 12, 21)
    private val server = Server()
    private val saver = MedicationCheckSaver(server, CoroutineScope(UnconfinedTestDispatcher()))

    @Test
    fun changes_areSavedOneByOneInTapOrder() =
        runTest(UnconfinedTestDispatcher()) {
            val events = collectEvents()
            listOf("a", "b", "c").forEach { saver.save(change(it)) }

            // 앞의 저장이 끝나기 전에는 다음 것을 보내지 않음
            assertEquals(listOf("a"), server.requested)
            repeat(3) { server.answer(success()) }

            assertEquals(listOf("a", "b", "c"), server.requested)
            assertEquals(listOf(setOf(0), setOf(1), setOf(2)), events.finishedIds())
        }

    @Test
    fun rejectedChange_doesNotStopTheRest() =
        runTest(UnconfinedTestDispatcher()) {
            val events = collectEvents()
            val failures = collectFailures()
            listOf("a", "b").forEach { saver.save(change(it)) }

            server.answer(ApiResult.ServerError(ApiError("MEDICATION_NOT_DUE", ""), httpStatus = 409))
            server.answer(success())

            assertEquals(listOf("a", "b"), server.requested)
            assertEquals(listOf(null, success().data), events.finished().map { it.saved })
            assertEquals(1, failures.size)
        }

    @Test
    fun lostConnection_failsAllWaitingChangesOnce() =
        runTest(UnconfinedTestDispatcher()) {
            val events = collectEvents()
            val failures = collectFailures()
            listOf("a", "b", "c").forEach { saver.save(change(it)) }

            server.answer(ApiResult.NetworkError(IllegalStateException()))

            assertEquals(listOf("a"), server.requested)
            assertEquals(listOf(setOf(0, 1, 2)), events.finishedIds())
            assertEquals(1, failures.size)

            // 연결이 돌아온 뒤에 누른 체크는 다시 저장
            saver.save(change("d"))
            server.answer(success())
            assertEquals(listOf("a", "d"), server.requested)
        }

    @Test
    fun screenOpenedDuringSave_receivesWaitingChanges() =
        runTest(UnconfinedTestDispatcher()) {
            listOf("a", "b").forEach { saver.save(change(it)) }

            val events = collectEvents()

            assertEquals(
                MedicationCheckSaveEvent.Added(listOf(PendingCheck(0, change("a")), PendingCheck(1, change("b")))),
                events.single(),
            )
        }

    private fun TestScope.collectEvents(): List<MedicationCheckSaveEvent> =
        mutableListOf<MedicationCheckSaveEvent>().also { events -> backgroundScope.launch { saver.events.collect { events += it } } }

    private fun TestScope.collectFailures(): List<Unit> =
        mutableListOf<Unit>().also { failures -> backgroundScope.launch { saver.failures.collect { failures += it } } }

    private fun List<MedicationCheckSaveEvent>.finished() = filterIsInstance<MedicationCheckSaveEvent.Finished>()

    private fun List<MedicationCheckSaveEvent>.finishedIds() = finished().map { it.ids }

    private fun change(medicationId: String) =
        MedicationCheckChange(date, listOf(MedicationCheckKey(MedicationTimeSlot.MORNING, "bundle", medicationId)), checked = true)

    private fun success() =
        ApiResult.Success(DailyMedicationChecks(date, emptyList(), DailyMedicationProgress(date, 0, 0), hasRegisteredMedication = true))

    /** 답을 줄 때까지 저장을 끝내지 않는 서버 */
    private class Server : MedicationCheckRepository {
        val requested = mutableListOf<String>()
        private var waiting = CompletableDeferred<ApiResult<DailyMedicationChecks>>()

        fun answer(result: ApiResult<DailyMedicationChecks>) {
            val current = waiting
            waiting = CompletableDeferred()
            current.complete(result)
        }

        override suspend fun setChecked(
            date: LocalDate,
            keys: List<MedicationCheckKey>,
            checked: Boolean,
        ): ApiResult<DailyMedicationChecks> {
            requested += keys.single().medicationId
            return waiting.await()
        }

        override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> = error("조회하지 않음")

        override suspend fun getProgress(
            from: LocalDate,
            to: LocalDate,
        ): ApiResult<List<DailyMedicationProgress>> = error("조회하지 않음")
    }
}
