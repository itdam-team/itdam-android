package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.DiseaseRecord
import com.itdam.app.domain.model.DrugReactionRecord
import com.itdam.app.domain.model.HealthCard
import com.itdam.app.domain.model.HealthCardEntryState
import com.itdam.app.domain.model.HealthCardSection
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.HospitalizationRecord
import com.itdam.app.domain.model.MedicalDeviceRecord
import com.itdam.app.domain.model.MedicalHistoryItem
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.model.RecordPeriod
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.model.SurgeryRecord
import com.itdam.app.domain.repository.MedicationBundleRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class FakeHealthCardRepositoryTest {
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val account = FakeAccount().apply { changeStage(SignupStage.COMPLETED) }
    private val store = FakeMedicationStore(timeProvider)
    private val questionnaire = FakeQuestionnaireRepository(store)
    private val bundles = FakeMedicationBundleRepository(store)
    private val sharingStore = FakeHealthCardSharingStore(timeProvider)
    private val repository = FakeHealthCardRepository(FakeSignupRepository(account), questionnaire, bundles, sharingStore, timeProvider)

    @Test
    fun beforeAnswering_everySectionIsNotEntered() =
        runTest {
            deleteAllBundles()

            val card = card()

            assertEquals(account.basicInfo, card.basicInfo)
            assertEquals(HealthCardEntryState.NOT_ENTERED, card.diseases.state)
            assertEquals(HealthCardEntryState.NOT_ENTERED, card.drugReactions.state)
            assertEquals(HealthCardEntryState.NOT_ENTERED, card.medicalHistory.state)
            assertEquals(HealthCardEntryState.NOT_ENTERED, card.medications.state)
        }

    @Test
    fun noAndSkipped_areDistinguished() =
        runTest {
            questionnaire.saveDiagnosedDiseases(PresenceAnswer.NO, emptyList())
            questionnaire.saveDrugReactions(RecordAnswer(PresenceAnswer.SKIPPED, emptyList()))

            assertEquals(HealthCardEntryState.NONE, card().diseases.state)
            assertEquals(HealthCardEntryState.NOT_ENTERED, card().drugReactions.state)
        }

    @Test
    fun diseases_showNames() =
        runTest {
            questionnaire.saveDiagnosedDiseases(PresenceAnswer.YES, listOf("가상병 가", "가상병 나"))
            questionnaire.saveDiseaseRecords(listOf(DiseaseRecord("가상병 가"), DiseaseRecord("가상병 나")))

            assertEquals(HealthCardSection(HealthCardEntryState.ENTERED, listOf("가상병 가", "가상병 나")), card().diseases)
        }

    @Test
    fun drugReactions_countRecordsWithoutDrugName() =
        runTest {
            questionnaire.saveDrugReactions(
                RecordAnswer(
                    PresenceAnswer.YES,
                    listOf(DrugReactionRecord("가상약X정", "가상 증상"), DrugReactionRecord(null, "가상 증상")),
                ),
            )
            assertEquals(HealthCardSection(HealthCardEntryState.ENTERED, listOf("가상약X정")), card().drugReactions)
            assertEquals(1, card().unnamedDrugReactionCount)

            // 약 이름이 하나도 없어도 적은 기록이 있으면 입력 안 함으로 바꾸지 않음
            questionnaire.saveDrugReactions(RecordAnswer(PresenceAnswer.YES, listOf(DrugReactionRecord(null, "가상 증상"))))
            assertEquals(HealthCardSection(HealthCardEntryState.ENTERED), card().drugReactions)
            assertEquals(1, card().unnamedDrugReactionCount)
        }

    @Test
    fun drugReactions_mergeOnlySameNames() =
        runTest {
            val records =
                listOf(
                    DrugReactionRecord("가상약X정", "가상 증상 가"),
                    DrugReactionRecord("가상약Y정", "가상 증상 가"),
                    DrugReactionRecord("가상약X정", "가상 증상 나"),
                    DrugReactionRecord(null, "가상 증상 가"),
                    DrugReactionRecord(null, "가상 증상 나"),
                )
            val saved = questionnaire.saveDrugReactions(RecordAnswer(PresenceAnswer.YES, records)).getOrNull()

            assertEquals(listOf("가상약X정", "가상약Y정"), card().drugReactions.items)
            assertEquals(2, card().unnamedDrugReactionCount)
            // 문진에 적은 기록은 그대로 남음
            assertEquals(records.size, saved?.records?.size)
            assertEquals(saved, questionnaire.getDrugReactions().getOrNull())
        }

    @Test
    fun medicalHistory_mergesThreeAnswers() =
        runTest {
            val none = PresenceAnswer.NO
            questionnaire.saveSurgeries(RecordAnswer(none, emptyList()))
            questionnaire.saveHospitalizations(RecordAnswer(none, emptyList()))
            assertEquals(HealthCardEntryState.NOT_ENTERED, card().medicalHistory.state)

            questionnaire.saveMedicalDevices(RecordAnswer(none, emptyList()))
            assertEquals(HealthCardEntryState.NONE, card().medicalHistory.state)

            val year = RecordPeriod.Year(2021)
            questionnaire.saveSurgeries(RecordAnswer(PresenceAnswer.YES, listOf(SurgeryRecord("가상 수술", null))))
            questionnaire.saveHospitalizations(RecordAnswer(PresenceAnswer.YES, listOf(HospitalizationRecord("가상 이유", year, null))))
            questionnaire.saveMedicalDevices(RecordAnswer(PresenceAnswer.YES, listOf(MedicalDeviceRecord("가상 기구", year, null))))
            assertEquals(
                listOf(MedicalHistoryItem("가상 수술", null), MedicalHistoryItem("가상 이유", year), MedicalHistoryItem("가상 기구", year)),
                card().medicalHistory.items,
            )
        }

    @Test
    fun medications_excludeEndedAndRepeatedNames() =
        runTest {
            deleteAllBundles()
            registerBundle("가상약X정" to 1, "가상약Y정" to null)
            registerBundle("가상약Y정" to 30)

            assertEquals(HealthCardSection(HealthCardEntryState.ENTERED, listOf("가상약Y정")), card().medications)
        }

    @Test
    fun medications_areNoneWhenAllEndedOrAnsweredNo() =
        runTest {
            deleteAllBundles()
            registerBundle("가상약X정" to 1)
            assertEquals(HealthCardEntryState.NONE, card().medications.state)

            // 약을 모두 지우면 답이 있어요로 남아도 입력 안 함
            deleteAllBundles()
            assertEquals(HealthCardEntryState.NOT_ENTERED, card().medications.state)

            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.NO)
            assertEquals(HealthCardEntryState.NONE, card().medications.state)
        }

    @Test
    fun lastModifiedOn_changesOnlyWhenContentChanges() =
        runTest {
            assertEquals(LocalDate(2026, 12, 22), card().lastModifiedOn)

            timeProvider.instant += 1.days
            assertEquals(LocalDate(2026, 12, 22), card().lastModifiedOn)

            // 공개 항목은 건강정보가 아니라 고친 날을 바꾸지 않음
            sharingStore.visibleItems = setOf(HealthCardSharingItem.MEDICATIONS)
            assertEquals(setOf(HealthCardSharingItem.MEDICATIONS), card().visibleItems)
            assertEquals(LocalDate(2026, 12, 22), card().lastModifiedOn)

            questionnaire.saveDiagnosedDiseases(PresenceAnswer.NO, emptyList())
            assertEquals(LocalDate(2026, 12, 23), card().lastModifiedOn)
        }

    @Test
    fun withoutBasicInfo_fails() =
        runTest {
            val emptyAccountRepository =
                FakeHealthCardRepository(FakeSignupRepository(FakeAccount()), questionnaire, bundles, sharingStore, timeProvider)

            assertIs<ApiResult.UnknownError>(emptyAccountRepository.getHealthCard())
        }

    @Test
    fun medications_comeFromBundleRepository_andFailTogether() =
        runTest {
            var response: ApiResult<List<MedicationBundle>> = ApiResult.NetworkError(IllegalStateException())
            val server =
                object : MedicationBundleRepository by bundles {
                    override suspend fun getBundles(): ApiResult<List<MedicationBundle>> = response
                }
            val serverRepository =
                FakeHealthCardRepository(FakeSignupRepository(account), questionnaire, server, sharingStore, timeProvider)
            assertIs<ApiResult.UnknownError>(serverRepository.getHealthCard())

            val medication = Medication("70", "가상약Z정", "1정", setOf(MedicationTimeSlot.MORNING))
            response = ApiResult.Success(listOf(MedicationBundle("7", "새 약", LocalDate(2026, 12, 6), true, listOf(medication))))
            assertEquals(listOf("가상약Z정"), assertNotNull(serverRepository.getHealthCard().getOrNull()).medications.items)
        }

    private suspend fun card(): HealthCard = assertNotNull(repository.getHealthCard().getOrNull())

    private fun deleteAllBundles() {
        store.bundles.forEach { store.delete(it.id) }
    }

    /** 12월 6일부터 먹는 약봉투 등록, 약마다 이름과 투약일수이고 계속 먹는 약이면 null */
    private fun registerBundle(vararg medications: Pair<String, Int?>) {
        store.create(
            MedicationBundleInput(
                name = "가상 묶음",
                startDate = LocalDate(2026, 12, 6),
                isNotificationEnabled = false,
                medications =
                    medications.map { (name, days) ->
                        MedicationInput(name = name, dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING), days = days)
                    },
            ),
        )
    }
}
