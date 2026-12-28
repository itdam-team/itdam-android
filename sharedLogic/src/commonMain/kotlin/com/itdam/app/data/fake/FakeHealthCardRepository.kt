package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.DrugReactionRecord
import com.itdam.app.domain.model.HealthCard
import com.itdam.app.domain.model.HealthCardEntryState
import com.itdam.app.domain.model.HealthCardSection
import com.itdam.app.domain.model.MedicalHistoryItem
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.repository.HealthCardRepository
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.rule.isEndedOn
import kotlinx.datetime.LocalDate

/**
 * 가짜 건강 카드 저장소, 저장한 기본 정보와 문진 답, 등록한 약으로 카드를 만듦
 * 서버를 쓰는 앱에서도 저장한 값이 보이도록 기본 정보는 가입 저장소, 문진 답은 문진 저장소, 약은 약 묶음 저장소에서 조회
 * 마지막으로 고친 날은 앞서 조회했을 때와 내용이 달라진 날
 * 임시 - 건강 카드 API 배포되면 실제 저장소로 교체
 */
public class FakeHealthCardRepository(
    private val signupRepository: SignupRepository,
    private val questionnaireRepository: QuestionnaireRepository,
    private val medicationBundleRepository: MedicationBundleRepository,
    private val sharingStore: FakeHealthCardSharingStore,
    private val timeProvider: TimeProvider,
) : HealthCardRepository,
    ResettableFakeData {
    private var lastCard: HealthCard? = null

    override fun reset() {
        lastCard = null
    }

    override suspend fun getHealthCard(): ApiResult<HealthCard> {
        val basicInfo = signupRepository.getBasicInfo().getOrNull() ?: return loadFailed()
        val diseases = questionnaireRepository.getDiagnosedDiseases().getOrNull() ?: return loadFailed()
        val drugReactions = questionnaireRepository.getDrugReactions().getOrNull() ?: return loadFailed()
        val medicalHistory = getMedicalHistory() ?: return loadFailed()
        val currentMedication = questionnaireRepository.getCurrentMedicationAnswer().getOrNull() ?: return loadFailed()
        val bundles = medicationBundleRepository.getBundles().getOrNull() ?: return loadFailed()

        val today = timeProvider.today()
        val card =
            healthCard(
                basicInfo = basicInfo,
                diseases = diseases.toSection { it.diseaseName },
                drugReactions = drugReactions,
                medicalHistory = medicalHistory,
                medications = medicationSection(bundles, currentMedication, today),
                today = today,
            )
        lastCard = card
        return ApiResult.Success(card)
    }

    private suspend fun getMedicalHistory(): HealthCardSection<MedicalHistoryItem>? {
        val surgeries = questionnaireRepository.getSurgeries().getOrNull() ?: return null
        val hospitalizations = questionnaireRepository.getHospitalizations().getOrNull() ?: return null
        val medicalDevices = questionnaireRepository.getMedicalDevices().getOrNull() ?: return null
        val items =
            surgeries.records.map { MedicalHistoryItem(it.name, it.period) } +
                hospitalizations.records.map { MedicalHistoryItem(it.reason, it.period) } +
                medicalDevices.records.map { MedicalHistoryItem(it.type, it.period) }
        val answers = listOf(surgeries.presence, hospitalizations.presence, medicalDevices.presence)
        return section(items, isNone = answers.all { it == PresenceAnswer.NO })
    }

    private fun healthCard(
        basicInfo: BasicInfo,
        diseases: HealthCardSection<String>,
        drugReactions: RecordAnswer<DrugReactionRecord>,
        medicalHistory: HealthCardSection<MedicalHistoryItem>,
        medications: HealthCardSection<String>,
        today: LocalDate,
    ): HealthCard {
        val card =
            HealthCard(
                basicInfo = basicInfo,
                diseases = diseases,
                drugReactions =
                    HealthCardSection(
                        state = drugReactions.toSection { it }.state,
                        // 카드에는 증상이 없어 같은 이름이 여러 개면 차이를 알 수 없으므로 하나로 합침
                        items = drugReactions.records.mapNotNull { it.drugName }.distinct(),
                    ),
                unnamedDrugReactionCount = drugReactions.records.count { it.drugName == null },
                medicalHistory = medicalHistory,
                medications = medications,
                lastModifiedOn = lastCard?.lastModifiedOn ?: today,
                visibleItems = sharingStore.visibleItems,
            )
        // 공개 항목만 바꾼 것은 건강정보를 고친 것이 아님
        val isUnchanged = lastCard?.copy(visibleItems = card.visibleItems)?.let { it == card } ?: true
        return if (isUnchanged) card else card.copy(lastModifiedOn = today)
    }
}

/** 기록이 있으면 있음, 모두 없다고 답했으면 없음, 하나라도 건너뛰었거나 답하지 않았으면 입력 안 함 */
private fun <T> section(
    items: List<T>,
    isNone: Boolean,
): HealthCardSection<T> =
    when {
        items.isNotEmpty() -> HealthCardSection(HealthCardEntryState.ENTERED, items)
        isNone -> HealthCardSection(HealthCardEntryState.NONE)
        else -> HealthCardSection(HealthCardEntryState.NOT_ENTERED)
    }

private fun <T, R> RecordAnswer<T>.toSection(transform: (T) -> R): HealthCardSection<R> =
    section(records.map(transform), isNone = presence == PresenceAnswer.NO)

/** 화면정의서 05-01: 지금 먹는 약이 있으면 약 이름, 등록한 약이 모두 끝났거나 [없어요]면 없음, 그 밖은 입력 안 함 */
private fun medicationSection(
    bundles: List<MedicationBundle>,
    answer: PresenceAnswer,
    today: LocalDate,
): HealthCardSection<String> {
    val names =
        bundles
            .flatMap { bundle -> bundle.medications.filterNot { it.isEndedOn(today, bundle.startDate) } }
            .map { it.name }
            .distinct()
    return section(names, isNone = bundles.isNotEmpty() || answer == PresenceAnswer.NO)
}

private fun loadFailed(): ApiResult<Nothing> = ApiResult.UnknownError(IllegalStateException(LOAD_FAILED_MESSAGE))

private const val LOAD_FAILED_MESSAGE = "기본 정보나 문진 답, 약을 불러오지 못함"
