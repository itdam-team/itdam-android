package com.itdam.app.domain.model

/**
 * 가입할 때 동의받는 약관 · 방침 문서의 현재 판
 *
 * @param version 동의를 저장할 때 함께 보내는 문서 버전
 * @param url 전문 페이지 주소, 아직 없으면 null
 */
public data class ConsentDocument(
    public val type: ConsentDocumentType,
    public val version: String,
    public val url: String?,
)

/** 가입할 때 동의받는 문서 종류 */
public enum class ConsentDocumentType {
    /** 서비스 이용약관 */
    TERMS_OF_SERVICE,

    /** 개인정보 처리방침 */
    PRIVACY_POLICY,

    /** 건강정보 수집 · 이용방침 */
    HEALTH_INFORMATION,
}
