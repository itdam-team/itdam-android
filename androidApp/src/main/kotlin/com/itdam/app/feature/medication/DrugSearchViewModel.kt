package com.itdam.app.feature.medication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.DrugCandidate
import com.itdam.app.domain.repository.DrugSearchRepository
import com.itdam.app.domain.rule.drugSearchQuery
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * 04-06 약 이름 칸의 검색 후보, 입력을 잠깐 멈추면 검색
 * 후보가 없거나 검색에 실패하면 비워 두고, 적은 이름 그대로 저장할 수 있게 함
 */
internal class DrugSearchViewModel(
    private val drugSearchRepository: DrugSearchRepository,
) : ViewModel() {
    private val mutableCandidates = MutableStateFlow<List<DrugCandidate>>(emptyList())
    val candidates: StateFlow<List<DrugCandidate>> = mutableCandidates.asStateFlow()

    private val mutableIsSettling = MutableStateFlow(false)

    /**
     * 후보가 뜨거나 바뀌거나 접힌 직후인지, 이때 화면을 누르면 자리가 바뀐 다른 것이 눌리므로 받지 않음
     * 다른 약이 골라지거나 시간대가 바뀐 줄 모르고 저장하는 것을 막기 위함
     */
    val isSettling: StateFlow<Boolean> = mutableIsSettling.asStateFlow()

    private var searchJob: Job? = null
    private var settleJob: Job? = null

    /** 이름을 고칠 때마다 호출, 새 결과가 올 때까지는 앞의 후보를 그대로 보여 줌 */
    fun search(name: String) {
        searchJob?.cancel()
        val query = drugSearchQuery(name)
        if (query == null) {
            show(emptyList())
            return
        }
        searchJob =
            viewModelScope.launch {
                delay(TypingPause)
                show(drugSearchRepository.searchDrugs(query).getOrNull().orEmpty())
            }
    }

    /** 후보를 고르거나 다른 칸으로 옮기거나 시트를 닫을 때, 늦게 온 결과가 다시 뜨지 않게 검색도 멈춤 */
    fun close() {
        searchJob?.cancel()
        show(emptyList())
    }

    private fun show(candidates: List<DrugCandidate>) {
        if (mutableCandidates.value == candidates) return
        mutableCandidates.value = candidates
        settleJob?.cancel()
        mutableIsSettling.value = true
        settleJob =
            viewModelScope.launch {
                delay(SettleTime)
                mutableIsSettling.value = false
            }
    }

    private companion object {
        /** 글자를 적을 때마다 요청하지 않도록 기다리는 시간 */
        val TypingPause = 300.milliseconds

        /** 후보가 바뀐 뒤 누르기를 받지 않는 시간, 02-03 팝업과 같음 */
        val SettleTime = 500.milliseconds
    }
}
