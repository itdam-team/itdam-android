// 임시 - 도메인 모델 나오면 교체
// 서버에서 받는 가입 정보가 아닌, 화면 이동 뼈대에서 시작 화면 분기 확인용 가짜 값
package com.itdam.app.navigation

/** 가입을 어디까지 마쳤는지, 시작 화면이 첫 화면을 고를 때 사용 */
internal enum class SignupStage {
    /** 로그인 전 */
    NOT_LOGGED_IN,

    /** 로그인했지만 서비스 이용 동의 전 */
    CONSENT_PENDING,

    /** 동의했지만 기본 정보 입력 전 */
    BASIC_INFO_PENDING,

    /** 가입 완료 */
    COMPLETED,
}

/** 앱이 켜져 있는 동안 가입 단계를 메모리에 들고 있는 보관소, 앱을 다시 열면 로그인 전으로 초기화 */
internal class SignupStageHolder(
    internal var stage: SignupStage = SignupStage.NOT_LOGGED_IN,
)
