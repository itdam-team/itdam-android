package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.domain.model.ShareLinkIssue
import com.itdam.app.domain.repository.ShareLinkRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 03-06 QR 바로가기 시트, 열 때마다 열람 링크를 새로 발급하고 열려 있는 동안 만료되면 다시 발급
 * 닫으면 다시 발급하지 않음
 */
internal class QrShortcutViewModel(
    private val shareLinkRepository: ShareLinkRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(QrShortcutUiState())
    val uiState: StateFlow<QrShortcutUiState> = mutableUiState.asStateFlow()

    private var issueJob: Job? = null

    /** 『상세 레포트 QR』, 시트를 열고 링크 발급 */
    fun open() {
        mutableUiState.value = QrShortcutUiState(isOpen = true)
        issue()
    }

    /** 시트를 닫고 다시 발급을 멈춤 */
    fun close() {
        issueJob?.cancel()
        mutableUiState.value = QrShortcutUiState()
    }

    /** 발급 실패 뒤 [다시 시도] */
    fun retry() {
        mutableUiState.update { it.copy(isLoadFailed = false) }
        issue()
    }

    private fun issue() {
        issueJob?.cancel()
        issueJob =
            viewModelScope.launch {
                while (true) {
                    val result = shareLinkRepository.issueShareLink()
                    if (result !is ApiResult.Success) {
                        mutableUiState.update { it.copy(isLoadFailed = true) }
                        return@launch
                    }
                    mutableUiState.update { it.copy(issue = result.data, isLoadFailed = false) }
                    val link = (result.data as? ShareLinkIssue.Issued)?.link ?: return@launch
                    // 화면정의서 03-06: 시트가 열려 있는 동안 만료되면 자동으로 다시 발급
                    delay(link.expiresAt - timeProvider.now())
                }
            }
    }
}
