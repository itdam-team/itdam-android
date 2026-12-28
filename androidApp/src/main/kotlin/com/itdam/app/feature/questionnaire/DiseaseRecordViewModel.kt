package com.itdam.app.feature.questionnaire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.domain.model.DiseaseRecord
import com.itdam.app.domain.model.RecordPeriod
import com.itdam.app.domain.model.TreatmentStatus
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.rule.QuestionnaireLimits
import com.itdam.app.domain.rule.limitedInput
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 01-06 병별 기록, 고른 병마다 진단 시기 · 병원 · 치료 여부 입력과 [작성 내용 저장] 처리 */
internal class DiseaseRecordViewModel(
    private val questionnaireRepository: QuestionnaireRepository,
    private val signupRepository: SignupRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(DiseaseRecordUiState())
    val uiState: StateFlow<DiseaseRecordUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<DiseaseRecordEvent>(Channel.BUFFERED)
    val events: Flow<DiseaseRecordEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    /**
     * 고른 병과 병별 기록, 연도 목록 조회, 불러오지 못하면 다시 시도 화면
     * 처음에는 입력 완료가 아닌 첫 카드만 펼침
     */
    fun load() {
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch {
            val diseases = questionnaireRepository.getDiagnosedDiseases()
            val years = signupRepository.loadSelectableYears(timeProvider)
            if (diseases !is ApiResult.Success || years !is ApiResult.Success) {
                mutableUiState.update { it.copy(loadState = LoadState.LoadFailed) }
                return@launch
            }
            val records = diseases.data.records
            val firstIncomplete = records.firstOrNull { !it.isComplete }?.diseaseName
            mutableUiState.update {
                it.copy(
                    loadState = LoadState.Loaded,
                    records = records,
                    savedRecords = records,
                    expandedDiseases = setOfNotNull(firstIncomplete),
                    years = years.data,
                )
            }
        }
    }

    /** [펼치기] · [접기], 여러 카드를 함께 펼칠 수 있고 접어도 적은 값은 남음 */
    fun toggleExpanded(diseaseName: String) {
        mutableUiState.update { state ->
            val expanded = state.expandedDiseases
            state.copy(expandedDiseases = if (diseaseName in expanded) expanded - diseaseName else expanded + diseaseName)
        }
    }

    /** 진단 시기 칸, 01-11 연도 고르기 시트를 엶 */
    fun openPeriodPicker(diseaseName: String) {
        updateInput { it.copy(periodPickingDisease = diseaseName) }
    }

    /** 시트의 [닫기]나 바깥, 칸은 그대로 */
    fun closePeriodPicker() {
        mutableUiState.update { it.copy(periodPickingDisease = null) }
    }

    /** 시트에서 고른 시기를 칸에 넣고 시트를 닫음 */
    fun selectPeriod(period: RecordPeriod) {
        val diseaseName = mutableUiState.value.periodPickingDisease ?: return
        updateRecord(diseaseName) { it.copy(period = period) }
        closePeriodPicker()
    }

    /** 병원 이름 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeHospitalName(
        diseaseName: String,
        name: String,
    ) {
        updateRecord(diseaseName) {
            it.copy(hospitalName = limitedInput(it.hospitalName.orEmpty(), name, QuestionnaireLimits.HOSPITAL_NAME_MAX_LENGTH))
        }
    }

    /** [병원을 몰라요], 체크하면 병원 이름을 비우고 칸을 막음 */
    fun toggleHospitalUnknown(diseaseName: String) {
        updateRecord(diseaseName) { record ->
            val unknown = !record.isHospitalUnknown
            record.copy(isHospitalUnknown = unknown, hospitalName = if (unknown) null else record.hospitalName)
        }
    }

    /** 치료 여부 버튼, 고른 버튼을 다시 누르면 풀림 (01-03 혈액형과 같음) */
    fun toggleTreatment(
        diseaseName: String,
        treatment: TreatmentStatus,
    ) {
        updateRecord(diseaseName) { it.copy(treatment = if (it.treatment == treatment) null else treatment) }
    }

    /**
     * [작성 내용 저장], 비워 둔 칸이 있어도 저장하고 병원 이름의 앞뒤 공백은 지움
     * 나가기 확인 팝업이 열려 있으면 저장하지 않음
     */
    fun save() {
        val state = mutableUiState.value
        if (!state.canSave || state.isLeaveDialogOpen) return
        val records = state.records.map { it.copy(hospitalName = it.hospitalName?.trim()?.ifEmpty { null }) }
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                when (questionnaireRepository.saveDiseaseRecords(records)) {
                    is ApiResult.Success -> {
                        mutableUiState.update { it.copy(savedRecords = it.records) }
                        DiseaseRecordEvent.Saved
                    }

                    else -> {
                        DiseaseRecordEvent.SaveFailed
                    }
                }
            mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
        }
    }

    /**
     * [뒤로], 바뀐 기록이 있으면 나가기 확인 팝업을 띄우고 참을 돌려주며 없으면 거짓
     * 저장 중에 나가면 저장이 취소될 수 있어, 팝업 없이 참을 돌려주고 화면에 머묾
     */
    fun requestLeave(): Boolean {
        val state = mutableUiState.value
        if (state.isSaving) return true
        if (!state.hasChanges) return false
        mutableUiState.update { it.copy(isLeaveDialogOpen = true) }
        return true
    }

    /** 나가기 확인 팝업의 [취소]나 바깥, 팝업만 닫고 입력 유지 */
    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(isLeaveDialogOpen = false) }
    }

    private fun updateRecord(
        diseaseName: String,
        transform: (DiseaseRecord) -> DiseaseRecord,
    ) {
        updateInput { state ->
            state.copy(records = state.records.map { if (it.diseaseName == diseaseName) transform(it) else it })
        }
    }

    // 저장 중에 고친 값은 저장되지 않으므로, 저장이 끝날 때까지 입력을 받지 않음
    private fun updateInput(change: (DiseaseRecordUiState) -> DiseaseRecordUiState) {
        mutableUiState.update { state -> if (state.isSaving) state else change(state) }
    }
}
