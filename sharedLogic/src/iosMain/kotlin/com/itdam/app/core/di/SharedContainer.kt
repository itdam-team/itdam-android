package com.itdam.app.core.di

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.data.dataModule
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.EnvelopeReadRepository
import com.itdam.app.domain.repository.HealthCardRepository
import com.itdam.app.domain.repository.HealthCardSharingRepository
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.MedicationCheckRepository
import com.itdam.app.domain.repository.NotificationRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.ShareLinkRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import org.koin.core.Koin
import org.koin.dsl.koinApplication

/**
 * iOS 앱에서 저장소와 화면에 필요한 공유 로직을 꺼내 쓰는 창구, 만들 때 넘긴 [AppConfig]로 공유 로직 시작
 * 만들 때마다 저장소와 mock 데이터가 따로 생기므로 앱에서는 시작할 때 하나만 만들어 사용
 * Preview와 테스트는 데이터가 섞이지 않도록 각자 하나씩 만들어 사용
 */
public class SharedContainer(
    config: AppConfig,
) {
    // 전역 Koin을 쓰면 하나만 시작할 수 있어 창구마다 따로 생성
    private val koin: Koin = koinApplication { modules(coreModule(config), dataModule(config)) }.koin

    /** 로그인과 가입 단계 */
    public val authRepository: AuthRepository get() = koin.get()

    /** 서비스 이용 동의와 기본 정보 */
    public val signupRepository: SignupRepository get() = koin.get()

    /** 문진 */
    public val questionnaireRepository: QuestionnaireRepository get() = koin.get()

    /** 진료 */
    public val visitRepository: VisitRepository get() = koin.get()

    /** 진료 열람 링크 */
    public val shareLinkRepository: ShareLinkRepository get() = koin.get()

    /** 복약 체크 */
    public val medicationCheckRepository: MedicationCheckRepository get() = koin.get()

    /** 약 묶음 */
    public val medicationBundleRepository: MedicationBundleRepository get() = koin.get()

    /** 약봉투 읽기 */
    public val envelopeReadRepository: EnvelopeReadRepository get() = koin.get()

    /** 건강 카드 */
    public val healthCardRepository: HealthCardRepository get() = koin.get()

    /** 건강 카드 공개 설정 */
    public val healthCardSharingRepository: HealthCardSharingRepository get() = koin.get()

    /** 알림 설정과 받은 알림 */
    public val notificationRepository: NotificationRepository get() = koin.get()

    /** 현재 시각, 오늘 날짜가 필요한 화면은 기기 시계 대신 사용 */
    public val timeProvider: TimeProvider get() = koin.get()

    /** 화면에 보여 줄 문진 항목 상태 조회 */
    public val questionnaireStatusLoader: QuestionnaireStatusLoader get() = koin.get()

    /** debug 가입 단계 화면에서 바꿀 가짜 계정, mock 저장소를 쓰지 않으면 null */
    public val fakeAccount: FakeAccount? = if (config.useMock) koin.get() else null
}
