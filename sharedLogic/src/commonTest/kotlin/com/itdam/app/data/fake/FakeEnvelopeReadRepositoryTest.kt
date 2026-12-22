package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.MedicationField
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FakeEnvelopeReadRepositoryTest {
    private val capturedOn = LocalDate(2026, 12, 22)

    @Test
    fun read_leavesUnreadFieldsEmpty() =
        runTest {
            val reading = assertNotNull(FakeEnvelopeReadRepository().readEnvelope(ByteArray(0), capturedOn).getOrNull())

            assertEquals(LocalDate(2026, 12, 21), reading.dispensingDate)
            assertEquals(3, reading.medications.size)
            val unread = reading.medications.single { it.needsCheck.isNotEmpty() }
            assertEquals(setOf(MedicationField.TIME_SLOTS, MedicationField.DAYS), unread.needsCheck)
            assertTrue(unread.timeSlots.isEmpty())
            assertNull(unread.days)
            assertNotNull(unread.timingText)
        }

    @Test
    fun failing_returnsNoReading() =
        runTest {
            val result = FakeEnvelopeReadRepository(isFailing = true).readEnvelope(ByteArray(0), capturedOn)

            assertIs<ApiResult.UnknownError>(result)
        }
}
