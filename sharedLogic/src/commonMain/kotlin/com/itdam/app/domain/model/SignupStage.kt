package com.itdam.app.domain.model

/** 가입을 어디까지 마쳤는지, 시작 화면과 로그인 뒤 첫 화면을 고를 때 사용 */
public enum class SignupStage {
    /** 로그인 전 */
    NOT_LOGGED_IN,

    /** 로그인했지만 서비스 이용 동의 전 */
    CONSENT_PENDING,

    /** 동의했지만 기본 정보 입력 전 */
    BASIC_INFO_PENDING,

    /** 가입 완료 */
    COMPLETED,
}
