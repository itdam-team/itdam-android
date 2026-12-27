package com.itdam.app.feature.signup

import com.itdam.app.domain.model.ConsentDocumentType
import com.itdam.app.domain.model.ServiceConsent

/** 01-02 동의 줄 네 개, [document]가 있는 줄만 오른쪽 화살표로 전문을 엶 */
internal enum class ConsentTerm(
    val label: String,
    val document: ConsentDocumentType?,
) {
    FOURTEEN_OR_OLDER("만 14세 이상입니다", document = null),
    TERMS_OF_SERVICE("서비스 이용약관 동의", document = ConsentDocumentType.TERMS_OF_SERVICE),
    PRIVACY_POLICY("개인정보 처리방침", document = ConsentDocumentType.PRIVACY_POLICY),
    HEALTH_INFORMATION("건강정보 수집·이용방침", document = ConsentDocumentType.HEALTH_INFORMATION),
}

/**
 * 01-02 서비스 이용 동의 화면 상태, 온보딩 위에 동의 시트가 열렸는지와 시트의 체크 표시
 * 시트를 닫아도 이 화면에 머무는 동안 체크는 그대로 둠
 */
internal data class ServiceConsentUiState(
    val isConsentSheetOpen: Boolean = false,
    val agreedTerms: Set<ConsentTerm> = emptySet(),
    val isSaving: Boolean = false,
) {
    val consent: ServiceConsent
        get() =
            ServiceConsent(
                isFourteenOrOlder = ConsentTerm.FOURTEEN_OR_OLDER in agreedTerms,
                termsOfService = ConsentTerm.TERMS_OF_SERVICE in agreedTerms,
                privacyPolicy = ConsentTerm.PRIVACY_POLICY in agreedTerms,
                healthInformation = ConsentTerm.HEALTH_INFORMATION in agreedTerms,
            )

    /** [전체 동의하기] 체크 표시, 네 줄이 모두 체크되면 체크 */
    val isAllAgreed: Boolean
        get() = consent.isAllRequiredAgreed

    /** [동의하고 시작하기] 활성 여부, 필수 동의를 모두 했고 저장 중이 아닐 때 */
    val canSubmit: Boolean
        get() = isAllAgreed && !isSaving
}

/** 01-02 서비스 이용 동의 화면에 한 번만 전하는 일 */
internal sealed interface ServiceConsentEvent {
    /** 동의를 저장해 01-03으로 이동 */
    data object Saved : ServiceConsentEvent

    /** 저장에 실패해 이 화면에 머물고 토스트 표시 */
    data object SaveFailed : ServiceConsentEvent

    /** 동의하는 사이 약관이 바뀌어 다시 확인하도록 토스트 표시 */
    data object DocumentsChanged : ServiceConsentEvent
}
