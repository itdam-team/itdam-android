package com.itdam.app.data.fake

import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.HealthCardSharingItem
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.minutes

/**
 * mock 저장소들이 함께 보는 공개 설정, 05-03에서 바꾼 동의와 항목이 QR 발급에도 바로 반영됨
 * 오늘 열람에 동의하고 항목을 모두 켠 상태로 시작
 * 임시 - 공개 설정 · 열람 링크 API 배포되면 실제 저장소로 교체
 */
public class FakeHealthCardSharingStore(
    private val timeProvider: TimeProvider,
) : ResettableFakeData {
    /** 의료진 열람에 동의한 날, 동의 전이면 null */
    public var consentedOn: LocalDate? = timeProvider.today()
        private set

    /** QR로 보여 줄 항목, 임시 - 기본값 정해지면 교체 */
    public var visibleItems: Set<HealthCardSharingItem> = HealthCardSharingItem.entries.toSet()

    /** 열람에 동의, 동의한 날은 오늘 */
    public fun agree() {
        consentedOn = timeProvider.today()
    }

    /** 열람 동의 철회 */
    public fun withdraw() {
        consentedOn = null
    }

    override fun reset() {
        agree()
        visibleItems = HealthCardSharingItem.entries.toSet()
    }
}

// 임시 - QR 유효 시간과 열람 시간 정해지면 교체, 화면정의서 03-06 · 05-03의 10분과 30분
internal val FakeLinkValidFor = 10.minutes
internal val FakeViewableFor = 30.minutes
