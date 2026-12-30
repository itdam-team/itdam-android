package com.itdam.app.domain.rule

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.repository.MedicationBundleRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class MedicationBundleRegistrarTest {
    private val store =
        FakeMedicationStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))).apply { bundles.forEach { delete(it.id) } }
    private val server = UnstableServer(FakeMedicationBundleRepository(store))
    private val registrar = MedicationBundleRegistrar(server)

    private val first = MedicationInput(name = "가상약X정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING), days = 3)
    private val second = MedicationInput(name = "가상약Y정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.DINNER))
    private val input = MedicationBundleInput("감기약", LocalDate(2026, 12, 20), isNotificationEnabled = true, listOf(first, second))

    @Test
    fun savedAgainAfterLostResponse_keepsOneBundle() =
        runTest {
            server.losesResponse = true
            assertIs<ApiResult.NetworkError>(registrar.register(input))

            server.losesResponse = false
            val saved = assertIs<ApiResult.Success<MedicationBundle>>(registrar.register(input)).data

            assertEquals(listOf(saved), store.bundles)
            // 내용이 같으면 고치지도 않음
            assertEquals(listOf("create", "list"), server.requests)
        }

    @Test
    fun editedAfterLostResponse_updatesSavedBundleKeepingMedicationIds() =
        runTest {
            server.losesResponse = true
            registrar.register(input)
            val savedIds =
                store.bundles
                    .single()
                    .medications
                    .map { it.id }

            // 앞의 약을 고치고 새 약을 맨 앞에 더함
            server.losesResponse = false
            val added = second.copy(name = "가상약Z정")
            val edited = input.copy(name = "바꾼 이름", medications = listOf(second, first.copy(dose = "2정"), added))
            registrar.register(edited)

            val bundle = store.bundles.single()
            assertEquals("바꾼 이름", bundle.name)
            assertEquals(listOf("가상약Y정", "가상약X정", "가상약Z정"), bundle.medications.map { it.name })
            assertEquals(listOf(savedIds[1], savedIds[0]), bundle.medications.take(2).map { it.id })
            assertTrue(bundle.medications.last().id !in savedIds)
        }

    @Test
    fun whenPreviousAttemptCannotBeChecked_sendsNothing() =
        runTest {
            server.losesResponse = true
            repeat(3) { assertIs<ApiResult.NetworkError>(registrar.register(input)) }
            assertEquals(listOf("create", "list", "list"), server.requests)

            server.losesResponse = false
            registrar.register(input)
            assertEquals(1, store.bundles.size)
        }

    @Test
    fun whenPreviousAttemptWasNotSaved_registersAgain() =
        runTest {
            server.isDown = true
            registrar.register(input)
            assertTrue(store.bundles.isEmpty())

            server.isDown = false
            assertIs<ApiResult.Success<MedicationBundle>>(registrar.register(input))
            assertEquals(1, store.bundles.size)
        }

    @Test
    fun whenUpdateResponseIsAlsoLost_sendsCurrentContentAgain() =
        runTest {
            server.losesResponse = true
            registrar.register(input)
            server.losesOnlyUpdateResponse = true
            server.losesResponse = false
            assertIs<ApiResult.NetworkError>(registrar.register(input.copy(name = "바꾼 이름")))

            // 처음 내용으로 되돌려도 서버에는 바꾼 이름이 있어 다시 보내야 함
            server.losesOnlyUpdateResponse = false
            assertIs<ApiResult.Success<MedicationBundle>>(registrar.register(input))
            assertEquals(listOf("감기약"), store.bundles.map { it.name })
        }

    @Test
    fun whenSavedBundleWasDeletedElsewhere_registersNewOne() =
        runTest {
            server.losesResponse = true
            registrar.register(input)
            server.losesOnlyUpdateResponse = true
            server.losesResponse = false
            registrar.register(input.copy(name = "바꾼 이름"))
            store.delete(store.bundles.single().id)

            server.losesOnlyUpdateResponse = false
            registrar.register(input.copy(name = "바꾼 이름"))
            assertEquals(listOf("바꾼 이름"), store.bundles.map { it.name })
        }

    @Test
    fun rejectedRegistration_isNotRemembered() =
        runTest {
            server.rejects = true
            registrar.register(input)
            server.rejects = false
            registrar.register(input)

            assertEquals(listOf("create", "create"), server.requests)
        }

    @Test
    fun anotherScreen_doesNotTouchBundleOfFailedRegistration() =
        runTest {
            server.losesResponse = true
            registrar.register(input)

            server.losesResponse = false
            MedicationBundleRegistrar(server).register(input.copy(name = "혈압약"))
            assertEquals(listOf("감기약", "혈압약"), store.bundles.map { it.name })
        }

    @Test
    fun resumedAfterRestart_keepsOneBundle() =
        runTest {
            val unconfirmed = mutableListOf<MedicationBundleInput?>()
            server.losesResponse = true
            MedicationBundleRegistrar(server, onUnconfirmedChange = unconfirmed::add).register(input)
            assertEquals(listOf<MedicationBundleInput?>(input), unconfirmed)

            server.losesResponse = false
            val edited = input.copy(startDate = LocalDate(2026, 12, 22))
            MedicationBundleRegistrar(server, unconfirmedInput = unconfirmed.last()).register(edited)

            assertEquals(LocalDate(2026, 12, 22), store.bundles.single().startDate)
        }

    @Test
    fun rejectedRegistration_isNotLeftUnconfirmed() =
        runTest {
            val unconfirmed = mutableListOf<MedicationBundleInput?>()
            server.rejects = true

            MedicationBundleRegistrar(server, onUnconfirmedChange = unconfirmed::add).register(input)

            assertEquals(listOf(input, null), unconfirmed)
        }

    /** 저장은 했지만 응답을 전하지 못하거나([losesResponse]) 요청을 아예 받지 못하는([isDown]) 서버 */
    private class UnstableServer(
        private val saved: MedicationBundleRepository,
    ) : MedicationBundleRepository by saved {
        val requests = mutableListOf<String>()
        var losesResponse = false
        var losesOnlyUpdateResponse = false
        var isDown = false
        var rejects = false

        override suspend fun getBundles(): ApiResult<List<MedicationBundle>> {
            requests += "list"
            return if (losesResponse || isDown) lost() else saved.getBundles()
        }

        override suspend fun createBundle(input: MedicationBundleInput): ApiResult<MedicationBundle> {
            requests += "create"
            if (rejects) return ApiResult.ServerError(ApiError("VALIDATION_FAILED", ""), httpStatus = 400)
            if (isDown) return lost()
            val result = saved.createBundle(input)
            return if (losesResponse) lost() else result
        }

        override suspend fun updateBundle(
            bundleId: String,
            input: MedicationBundleInput,
        ): ApiResult<MedicationBundle> {
            requests += "update"
            val result = saved.updateBundle(bundleId, input)
            return if (losesOnlyUpdateResponse) lost() else result
        }

        private fun lost(): ApiResult<Nothing> = ApiResult.NetworkError(IllegalStateException())
    }
}
