package com.itdam.app.feature.medication

import com.itdam.app.domain.model.MedicationBundle

/**
 * 약봉투 등록을 시작하는 화면이 촬영 화면과 04-05의 결과를 받는 창구
 * 결과를 카드에 바로 반영해, 돌아온 뒤 목록을 다시 조회하지 않음
 */
internal interface MedicationRegisterHost {
    /**
     * 사진에서 읽어 04-05에 넘길 약봉투, 04-05를 떠나면 비움
     * 건강정보라 화면 이동 값이나 파일에 담지 않고 메모리로만 넘김
     */
    val capturedEnvelope: CapturedEnvelope?

    /** 약봉투 촬영에서 글자를 읽음 */
    fun holdEnvelope(envelope: CapturedEnvelope)

    /** 04-05를 떠나 더 쓰지 않음 */
    fun releaseEnvelope()

    /** 04-05에서 새 약봉투를 저장함 */
    fun onBundleSaved(bundle: MedicationBundle)

    /** 카드의 연필로 들어간 04-05에서 고쳐 저장함 */
    fun onBundleUpdated(bundle: MedicationBundle)

    /** 카드의 연필로 들어간 04-05에서 삭제함 */
    fun onBundleDeleted(bundleId: String)
}

/** 저장된 묶음을 맨 아래에 더함, 응답을 받지 못한 등록을 목록에서 찾으면 이미 카드가 있는 묶음이 올 수 있어 겹치면 그 카드를 바꿈 */
internal fun List<MedicationBundle>.withSaved(bundle: MedicationBundle): List<MedicationBundle> =
    if (any { it.id == bundle.id }) map { if (it.id == bundle.id) bundle else it } else this + bundle
