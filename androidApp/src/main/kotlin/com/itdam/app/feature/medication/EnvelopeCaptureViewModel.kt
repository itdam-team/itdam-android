package com.itdam.app.feature.medication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.repository.EnvelopeReadRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/** 약봉투 촬영, 찍거나 고른 사진을 보내 글자를 읽고 취소 · 실패 · 다시 촬영 처리 */
internal class EnvelopeCaptureViewModel(
    private val envelopeReadRepository: EnvelopeReadRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(EnvelopeCaptureUiState())
    val uiState: StateFlow<EnvelopeCaptureUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<EnvelopeCaptureEvent>(Channel.BUFFERED)
    val events: Flow<EnvelopeCaptureEvent> = eventChannel.receiveAsFlow()

    private var captureJob: Job? = null

    /**
     * 촬영 버튼을 누르거나 앨범에서 사진을 고름, [prepare]로 사진을 준비해 이어서 읽고 이미 진행 중이면 받지 않음
     * 화면이 회전해 다시 만들어져도 끊기지 않도록 여기서 실행하므로, [prepare]는 Activity를 붙잡지 않아야 함
     */
    fun capture(prepare: suspend () -> EnvelopePreparation) {
        if (mutableUiState.value.step != EnvelopeCaptureStep.Ready) return
        showStep(EnvelopeCaptureStep.Preparing)
        captureJob =
            viewModelScope.launch {
                when (val preparation = prepare()) {
                    is EnvelopePreparation.Prepared -> read(preparation.image)
                    EnvelopePreparation.Failed -> showStep(EnvelopeCaptureStep.Failed(image = null))
                    EnvelopePreparation.Interrupted -> showStep(EnvelopeCaptureStep.Ready)
                }
            }
    }

    private suspend fun read(image: EnvelopeImage) {
        showStep(EnvelopeCaptureStep.Reading(image))
        val capturedOn = timeProvider.today()
        val result = withTimeoutOrNull(ReadTimeout) { envelopeReadRepository.readEnvelope(image.jpeg, capturedOn) }
        if (result is ApiResult.Success && result.data.medications.isNotEmpty()) {
            eventChannel.send(EnvelopeCaptureEvent.Read(CapturedEnvelope(reading = result.data, capturedOn = capturedOn)))
        } else {
            showStep(EnvelopeCaptureStep.Failed(image))
        }
    }

    /** 읽는 중의 [취소]와 실패 뒤의 [다시 촬영하기], 사진을 버리고 카메라 화면으로 돌아감 */
    fun backToCamera() {
        captureJob?.cancel()
        captureJob = null
        showStep(EnvelopeCaptureStep.Ready)
    }

    private fun showStep(step: EnvelopeCaptureStep) {
        mutableUiState.update { it.copy(step = step) }
    }
}

// 임시 - 글자 읽기 API 배포되면 교체, 지금 값은 API 명세 v0.3.1의 앱이 기다리는 최대 시간
private val ReadTimeout = 30.seconds
