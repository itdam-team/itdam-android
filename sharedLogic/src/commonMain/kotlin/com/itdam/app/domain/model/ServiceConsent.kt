package com.itdam.app.domain.model

/** 01-02 서비스 이용 동의의 필수 동의 네 줄, 동의 일시와 문서 버전은 서버가 기록 */
public data class ServiceConsent(
    public val isFourteenOrOlder: Boolean,
    public val termsOfService: Boolean,
    public val privacyPolicy: Boolean,
    public val healthInformation: Boolean,
) {
    /**
     * 필수 동의를 모두 했는지, 네 줄 모두 필수
     * 임시 - 화면정의서 설명은 "두 줄", 그림은 네 줄이라 그림을 따름 (2026-12-14 사용자 결정), 기획 확정되면 교체
     */
    public val isAllRequiredAgreed: Boolean
        get() = isFourteenOrOlder && termsOfService && privacyPolicy && healthInformation
}
