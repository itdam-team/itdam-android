package com.itdam.app.data.fake

import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.RhType
import com.itdam.app.domain.model.SignupStage
import kotlinx.datetime.LocalDate

/**
 * 가짜 서버의 계정 하나, 로그인 여부 · 가입 단계 · 기본 정보를 메모리에 들고 있음
 * 앱을 다시 열면 가입한 적 없는 처음 상태로 돌아감
 */
public class FakeAccount {
    /** 로그인했는지 */
    public var isLoggedIn: Boolean = false
        internal set

    /** 로그인했을 때의 가입 단계, 가입한 적 없는 계정은 동의 전부터 시작 */
    public var accountStage: SignupStage = SignupStage.CONSENT_PENDING
        internal set

    /** 저장한 기본 정보, 입력 전이면 null */
    public var basicInfo: BasicInfo? = null
        internal set

    /** 탈퇴할 때 다른 mock 저장소의 기록도 함께 지우는 일 */
    internal var onWithdrawn: () -> Unit = {}

    /** 지금 가입 단계, 로그인 전이면 [SignupStage.NOT_LOGGED_IN] */
    public val currentStage: SignupStage
        get() = if (isLoggedIn) accountStage else SignupStage.NOT_LOGGED_IN

    /** 탈퇴, 가입한 적 없는 처음 상태로 돌아가고 모든 기록을 지움 */
    internal fun withdraw() {
        isLoggedIn = false
        accountStage = SignupStage.CONSENT_PENDING
        basicInfo = null
        onWithdrawn()
    }

    /**
     * debug 가입 단계 화면에서 단계를 바꿀 때 사용
     * 로그인 전을 고르면 계정의 가입 단계는 그대로 두고 로그아웃만 함
     * 가입 완료를 고르면 기본 정보가 비어 있지 않도록 가상 기본 정보를 채움
     */
    public fun changeStage(stage: SignupStage) {
        if (stage == SignupStage.NOT_LOGGED_IN) {
            isLoggedIn = false
            return
        }
        isLoggedIn = true
        accountStage = stage
        if (stage == SignupStage.COMPLETED && basicInfo == null) {
            basicInfo = sampleBasicInfo
        }
    }
}

/** debug 화면에서 가입 완료로 바꿀 때 채우는 가상 기본 정보, 화면정의서 01-03 그림의 예시 값 */
private val sampleBasicInfo =
    BasicInfo(
        name = "홍길동",
        birthDate = LocalDate(year = 1958, month = 3, day = 2),
        gender = Gender.MALE,
        aboBloodType = AboBloodType.A,
        rhType = RhType.POSITIVE,
    )
