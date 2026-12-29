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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * 03-06 QR 바로가기 시트, 열 때마다 열람 링크를 새로 발급하고 열려 있는 동안 만료되면 다시 발급
 * 만료는 휴대폰 시계가 서버와 달라도 맞도록 링크를 받은 때부터 유효 시간을 세어 정함, 닫으면 다시 발급하지 않음
 */
internal class QrShortcutViewModel(
    private val shareLinkRepository: ShareLinkRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(QrShortcutUiState())
    val uiState: StateFlow<QrShortcutUiState> = mutableUiState.asStateFlow()

    private var issueJob: Job? = null

    /** 지금 링크가 만료되는 휴대폰 시각, 발급된 링크가 없으면 null */
    private var linkExpiresAt: Instant? = null

    /** 다른 화면으로 가 있어 다시 발급을 멈춘 상태 */
    private var isPaused = false

    /** 『상세 레포트 QR』, 시트를 열고 링크 발급 */
    fun open() {
        isPaused = false
        mutableUiState.value = QrShortcutUiState(isOpen = true)
        issue()
    }

    /** 시트를 닫고 다시 발급을 멈춤 */
    fun close() {
        isPaused = false
        issueJob?.cancel()
        linkExpiresAt = null
        mutableUiState.value = QrShortcutUiState()
    }

    /** 시트를 펼친 채 다른 화면으로 갈 때, 보이던 QR은 그대로 두고 다시 발급만 멈춤 */
    fun pause() {
        issueJob?.cancel()
        linkExpiresAt = null
        isPaused = true
    }

    /**
     * 시트가 다 펼쳐졌을 때, 받은 QR이 있으면 그대로 쓰고 없을 때만 발급
     * 떠나는 화면에서 시트가 마저 펼쳐질 수 있어 [pause]로 멈춘 동안에는 발급하지 않음
     */
    fun openIfNeeded() {
        if (!mutableUiState.value.isOpen && !isPaused) open()
    }

    /** 다른 화면에서 돌아왔을 때, 동의나 공개 항목이 바뀌었을 수 있어 [pause]로 멈췄으면 새로 발급 */
    fun resume() {
        if (isPaused) open()
    }

    /**
     * 화면이 다시 보일 때 호출, 그사이 만료됐으면 앞 QR을 지우고 바로 다시 발급
     * 휴대폰이 절전에 들면 [delay]가 멈춰 만료된 뒤에도 앞 QR이 남을 수 있음
     */
    fun reissueIfExpired() {
        val expiresAt = linkExpiresAt ?: return
        if (timeProvider.now() < expiresAt) return
        mutableUiState.update { it.copy(issue = null) }
        issue()
    }

    /** 발급 실패 뒤 [다시 시도] */
    fun retry() {
        mutableUiState.update { it.copy(isLoadFailed = false) }
        issue()
    }

    private fun issue() {
        issueJob?.cancel()
        linkExpiresAt = null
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
                    val validFor = link.validFor.coerceAtLeast(MinReissueInterval)
                    linkExpiresAt = timeProvider.now() + validFor
                    delay(validFor)
                }
            }
    }
}

// 임시 - QR 유효 시간 정해지면 교체, 새로 발급하면 아직 열지 않은 앞 링크가 폐기되므로 유효 시간이 잘못 와도 이보다 자주 발급하지 않음
private val MinReissueInterval = 1.minutes
