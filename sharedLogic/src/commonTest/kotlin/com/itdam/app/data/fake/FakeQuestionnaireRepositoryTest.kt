package com.itdam.app.data.fake

import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.DrugReactionRecord
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.model.RecordPeriod
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class FakeQuestionnaireRepositoryTest {
    private val store = FakeMedicationStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z")))
    private val repository = FakeQuestionnaireRepository(store)

    @Test
    fun allItems_startUnanswered() =
        runTest {
            val statuses = repository.getItemStatuses().getOrNull().orEmpty()

            assertTrue(QuestionnaireItem.entries.all { statuses[it] == QuestionnaireItemStatus.UNANSWERED })
        }

    @Test
    fun skip_marksUnansweredItemSkipped() =
        runTest {
            repository.saveDrugReactions(RecordAnswer(PresenceAnswer.SKIPPED, emptyList()))

            assertEquals(QuestionnaireItemStatus.SKIPPED, statusOf(QuestionnaireItem.DRUG_REACTION))
            assertEquals(RecordAnswer(PresenceAnswer.SKIPPED, emptyList()), repository.getDrugReactions().getOrNull())
        }

    @Test
    fun skip_keepsRecordsAlreadySavedWithYes() =
        runTest {
            val saved =
                repository
                    .saveDrugReactions(RecordAnswer(PresenceAnswer.YES, listOf(DrugReactionRecord(null, "가상 증상"))))
                    .getOrNull()
            repository.saveDiagnosedDiseases(PresenceAnswer.YES, listOf("가상병 가"))
            val diagnosed = repository.getDiagnosedDiseases().getOrNull()

            val skipped = repository.saveDrugReactions(RecordAnswer(PresenceAnswer.SKIPPED, emptyList())).getOrNull()
            repository.saveDiagnosedDiseases(PresenceAnswer.SKIPPED, emptyList())

            assertEquals(saved, skipped)
            assertEquals(saved, repository.getDrugReactions().getOrNull())
            assertEquals(diagnosed, repository.getDiagnosedDiseases().getOrNull())
            assertEquals(QuestionnaireItemStatus.COMPLETED, statusOf(QuestionnaireItem.DRUG_REACTION))
            assertEquals(QuestionnaireItemStatus.COMPLETED, statusOf(QuestionnaireItem.DIAGNOSED_DISEASE))
        }

    @Test
    fun skippingFirstQuestion_skipsWholeSurgeryItem() =
        runTest {
            repository.saveSurgeries(RecordAnswer(PresenceAnswer.SKIPPED, emptyList()))

            assertEquals(QuestionnaireItemStatus.SKIPPED, statusOf(QuestionnaireItem.SURGERY_HOSPITALIZATION))
        }

    @Test
    fun skippingMiddleQuestion_keepsAnswersOfOtherQuestions() =
        runTest {
            repository.saveSurgeries(RecordAnswer(PresenceAnswer.NO, emptyList()))
            repository.saveHospitalizations(RecordAnswer(PresenceAnswer.SKIPPED, emptyList()))

            assertEquals(PresenceAnswer.NO, repository.getSurgeries().getOrNull()?.presence)
            assertEquals(PresenceAnswer.SKIPPED, repository.getMedicalDevices().getOrNull()?.presence)
            assertEquals(QuestionnaireItemStatus.COMPLETED, statusOf(QuestionnaireItem.SURGERY_HOSPITALIZATION))

            // 뒤의 질문에 이미 답했으면 앞에서 건너뛰어도 그대로
            repository.saveMedicalDevices(RecordAnswer(PresenceAnswer.NO, emptyList()))
            repository.saveHospitalizations(RecordAnswer(PresenceAnswer.SKIPPED, emptyList()))
            assertEquals(PresenceAnswer.NO, repository.getMedicalDevices().getOrNull()?.presence)
        }

    @Test
    fun savingRecords_keepsExistingIdAndAddsNewOne() =
        runTest {
            val first = DrugReactionRecord(null, "가상 증상 가")
            val saved =
                repository
                    .saveDrugReactions(RecordAnswer(PresenceAnswer.YES, listOf(first)))
                    .getOrNull()
                    ?.records
                    .orEmpty()
            val edited = saved.first().copy(symptom = "고친 증상")

            val savedAgain =
                repository
                    .saveDrugReactions(RecordAnswer(PresenceAnswer.YES, listOf(edited, DrugReactionRecord(null, "가상 증상 나"))))
                    .getOrNull()
                    ?.records
                    .orEmpty()

            assertEquals(edited, savedAgain.first())
            assertEquals(2, savedAgain.mapNotNull { it.id }.toSet().size)
        }

    @Test
    fun clearingCurrentMedications_deletesBundlesAndAnswersNo() =
        runTest {
            repository.clearCurrentMedications()

            assertEquals(emptyList(), store.bundles)
            assertEquals(PresenceAnswer.NO, repository.getCurrentMedicationAnswer().getOrNull())
        }

    @Test
    fun reselectingDiseases_keepsRecordsOfDiseasesStillSelected() =
        runTest {
            repository.saveDiagnosedDiseases(PresenceAnswer.YES, listOf("가상병 가", "가상병 나"))
            val saved =
                repository
                    .getDiagnosedDiseases()
                    .getOrNull()
                    ?.records
                    .orEmpty()
            val detailed = saved.first().copy(period = RecordPeriod.Year(2022))
            repository.saveDiseaseRecords(listOf(detailed) + saved.drop(1))

            repository.saveDiagnosedDiseases(PresenceAnswer.YES, listOf("가상병 가", "가상병 다"))

            val reselected =
                repository
                    .getDiagnosedDiseases()
                    .getOrNull()
                    ?.records
                    .orEmpty()
            assertEquals(detailed, reselected.first())
            assertEquals(listOf("가상병 가", "가상병 다"), reselected.map { it.diseaseName })
            assertEquals(QuestionnaireItemStatus.COMPLETED, statusOf(QuestionnaireItem.DIAGNOSED_DISEASE))
        }

    @Test
    fun noDisease_clearsSelectedDiseases() =
        runTest {
            repository.saveDiagnosedDiseases(PresenceAnswer.YES, listOf("가상병 가"))
            repository.saveDiagnosedDiseases(PresenceAnswer.NO, listOf("가상병 가"))

            assertEquals(RecordAnswer(PresenceAnswer.NO, emptyList()), repository.getDiagnosedDiseases().getOrNull())
        }

    @Test
    fun diagnosedDisease_withDiseases_completesBeforeDiseaseRecords() =
        runTest {
            repository.saveDiagnosedDiseases(PresenceAnswer.YES, listOf("가상병 가"))
            assertEquals(QuestionnaireItemStatus.COMPLETED, statusOf(QuestionnaireItem.DIAGNOSED_DISEASE))
        }

    @Test
    fun diagnosedDisease_withoutDiseases_completesRightAway() =
        runTest {
            repository.saveDiagnosedDiseases(PresenceAnswer.NO, emptyList())

            assertEquals(QuestionnaireItemStatus.COMPLETED, statusOf(QuestionnaireItem.DIAGNOSED_DISEASE))
        }

    @Test
    fun surgeryHospitalization_completesOnlyAfterMedicalDevices() =
        runTest {
            repository.saveSurgeries(RecordAnswer(PresenceAnswer.NO, emptyList()))
            repository.saveHospitalizations(RecordAnswer(PresenceAnswer.NO, emptyList()))
            assertEquals(QuestionnaireItemStatus.UNANSWERED, statusOf(QuestionnaireItem.SURGERY_HOSPITALIZATION))

            repository.saveMedicalDevices(RecordAnswer(PresenceAnswer.NO, emptyList()))
            assertEquals(QuestionnaireItemStatus.COMPLETED, statusOf(QuestionnaireItem.SURGERY_HOSPITALIZATION))
        }

    @Test
    fun registeringMedication_answersCurrentMedicationWithYes() =
        runTest {
            val bundles = FakeMedicationBundleRepository(store)
            val item = QuestionnaireItem.CURRENT_MEDICATION
            // 미응답, 없어요, 건너뜀 어느 답이었든 있어요로 바뀜
            val changesBefore: List<suspend () -> Unit> =
                listOf(
                    {},
                    { repository.saveCurrentMedicationAnswer(PresenceAnswer.NO) },
                    {
                        // [있어요]는 바로 건너뜀으로 바뀌지 않아 [없어요]를 거침
                        repository.saveCurrentMedicationAnswer(PresenceAnswer.NO)
                        repository.saveCurrentMedicationAnswer(PresenceAnswer.SKIPPED)
                    },
                )

            changesBefore.forEach { changeBefore ->
                changeBefore()
                bundles.createBundle(bundleInput())

                assertEquals(PresenceAnswer.YES, repository.getCurrentMedicationAnswer().getOrNull())
                assertEquals(QuestionnaireItemStatus.COMPLETED, statusOf(item))
            }
        }

    @Test
    fun currentMedication_followsSavedAnswer() =
        runTest {
            repository.saveCurrentMedicationAnswer(PresenceAnswer.SKIPPED)
            assertEquals(QuestionnaireItemStatus.SKIPPED, statusOf(QuestionnaireItem.CURRENT_MEDICATION))

            repository.saveCurrentMedicationAnswer(PresenceAnswer.NO)
            assertEquals(PresenceAnswer.NO, repository.getCurrentMedicationAnswer().getOrNull())
            assertEquals(QuestionnaireItemStatus.COMPLETED, statusOf(QuestionnaireItem.CURRENT_MEDICATION))
        }

    private fun bundleInput() =
        MedicationBundleInput(
            name = "가상 묶음",
            startDate = LocalDate(2026, 12, 22),
            isNotificationEnabled = false,
            medications = listOf(MedicationInput(name = "가상약X정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING))),
        )

    private suspend fun statusOf(item: QuestionnaireItem): QuestionnaireItemStatus? = repository.getItemStatuses().getOrNull()?.get(item)
}
