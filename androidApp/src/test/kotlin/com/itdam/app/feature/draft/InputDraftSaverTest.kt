package com.itdam.app.feature.draft

import com.itdam.app.domain.model.InputDraft
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.MedicationBundleDraft
import com.itdam.app.domain.model.VisitMemoDraft
import com.itdam.app.domain.model.VisitMemoInput
import com.itdam.app.domain.model.VitalsDraft
import com.itdam.app.domain.repository.InputDraftRepository
import com.itdam.app.feature.MemoryInputDraftRepository
import com.itdam.app.feature.testInputDraftSaver
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InputDraftSaverTest {
    private val storage = MemoryInputDraftRepository()

    private fun medication(name: String) =
        MedicationBundleDraft(
            bundleName = name,
            startDate = LocalDate(2026, 11, 20),
            isNotificationEnabled = null,
            medications = emptyList(),
        )

    private fun memo(visitId: String) =
        VisitMemoDraft(
            visitId = visitId,
            input = VisitMemoInput(questions = listOf("가상 질문"), notes = emptyList(), vitals = VitalsDraft()),
            loaded = VisitMemoInput(questions = listOf(""), notes = emptyList(), vitals = VitalsDraft()),
        )

    @Test
    fun slowStorage_keepsOnlyLastInput() =
        runTest {
            val firstWrite = CompletableDeferred<Unit>()
            val written = mutableListOf<InputDraft>()
            val slow =
                object : InputDraftRepository by storage {
                    override suspend fun saveDraft(draft: InputDraft) {
                        written += draft
                        firstWrite.await()
                        storage.saveDraft(draft)
                    }
                }
            val saver = testInputDraftSaver(slow)

            listOf("가", "가나", "가나다").forEach { saver.save(medication(it)) }
            // 아직 쓰지 못한 내용도 바로 다시 열 수 있음
            assertEquals(medication("가나다"), saver.getDraft(InputDraftKey.Medication))

            firstWrite.complete(Unit)
            assertEquals(listOf<InputDraft>(medication("가"), medication("가나다")), written)
            assertEquals(medication("가나다"), storage.getDraft(InputDraftKey.Medication))
        }

    @Test
    fun deleteWhileWriting_leavesNothing() =
        runTest {
            val write = CompletableDeferred<Unit>()
            val slow =
                object : InputDraftRepository by storage {
                    override suspend fun saveDraft(draft: InputDraft) {
                        write.await()
                        storage.saveDraft(draft)
                    }
                }
            val saver = testInputDraftSaver(slow)
            saver.save(medication("가"))

            saver.delete(InputDraftKey.Medication)
            assertNull(saver.getDraft(InputDraftKey.Medication))
            write.complete(Unit)

            assertTrue(storage.drafts.isEmpty())
        }

    @Test
    fun deletedVisit_keepsOtherVisits() {
        val saver = testInputDraftSaver(storage)
        saver.save(memo("1"))
        saver.save(memo("2"))

        saver.deleteVisit("1")

        assertEquals(setOf<InputDraftKey>(InputDraftKey.Memo("2")), storage.drafts.keys.toSet())
    }

    @Test
    fun home_asksOncePerLaunchAndNotAgainAfterAnswer() =
        runTest {
            storage.saveDraft(memo("1"))
            val saver = testInputDraftSaver(storage)
            assertEquals(InputDraftKey.Memo("1"), saver.takeDraftToAsk())
            assertNull(saver.takeDraftToAsk())

            // 답하지 않고 꺼졌으면 다시 묻고, 답했으면 묻지 않음
            val restarted = testInputDraftSaver(storage)
            assertEquals(InputDraftKey.Memo("1"), restarted.takeDraftToAsk())
            restarted.markAsked(InputDraftKey.Memo("1"))
            assertNull(testInputDraftSaver(storage).takeDraftToAsk())
        }

    @Test
    fun home_neverAsksAboutInputOfThisLaunch() =
        runTest {
            val saver = testInputDraftSaver(storage)
            saver.save(memo("1"))

            assertNull(saver.takeDraftToAsk())
        }
}
