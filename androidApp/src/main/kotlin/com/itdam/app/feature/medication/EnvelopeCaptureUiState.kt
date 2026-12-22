package com.itdam.app.feature.medication

/** 약봉투 촬영 화면 상태, 촬영 · 읽는 중 · 읽지 못함이 같은 화면에서 이어짐 */
internal data class EnvelopeCaptureUiState(
    val step: EnvelopeCaptureStep = EnvelopeCaptureStep.Ready,
)

/** 약봉투 촬영의 단계 */
internal sealed interface EnvelopeCaptureStep {
    /** 카메라 화면을 보며 찍거나 앨범에서 고를 수 있음 */
    data object Ready : EnvelopeCaptureStep

    /** 찍거나 고른 사진을 줄이는 중, 카메라 화면은 그대로 두고 버튼만 끔 */
    data object Preparing : EnvelopeCaptureStep

    /** 사진을 보내 글자를 읽는 중, 사진 위에 안내와 [취소] */
    data class Reading(
        val image: EnvelopeImage,
    ) : EnvelopeCaptureStep

    /** 글자를 읽지 못함, 사진 자체를 열지 못했으면 [image] 없음 */
    data class Failed(
        val image: EnvelopeImage?,
    ) : EnvelopeCaptureStep
}

/** 보낼 크기로 줄인 약봉투 사진, 메모리에만 두고 파일이나 로그로 남기지 않음 */
internal class EnvelopeImage(
    val jpeg: ByteArray,
)

/** 약봉투 촬영에서 화면 밖으로 알리는 일 */
internal sealed interface EnvelopeCaptureEvent {
    /** 글자를 읽음, 읽은 약이 채워진 04-05로 */
    data class Read(
        val envelope: CapturedEnvelope,
    ) : EnvelopeCaptureEvent
}
