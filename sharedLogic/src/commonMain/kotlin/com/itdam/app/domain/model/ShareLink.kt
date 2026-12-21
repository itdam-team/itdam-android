package com.itdam.app.domain.model

import kotlin.time.Duration
import kotlin.time.Instant

/**
 * 의료진이 QR로 여는 건강 카드 열람 링크, 화면정의서 03-06 · 05-01 데이터 표 기준
 *
 * @param url 서버가 발급한 무작위 값이 든 열람 주소, 로그에 남기지 않음
 * @param expiresAt 만료 시각, 서버 시계 기준
 * @param validFor 유효 시간, 휴대폰 시계가 서버와 달라도 맞도록 다시 발급할 때는 링크를 받은 때부터 이 시간을 셈
 */
public data class ShareLink(
    public val url: String,
    public val expiresAt: Instant,
    public val validFor: Duration,
)

/** 열람 링크 발급 결과, 동의가 없거나 보여줄 항목이 없으면 QR 대신 안내를 보여 줌 */
public sealed interface ShareLinkIssue {
    /** 발급됨 */
    public data class Issued(
        public val link: ShareLink,
    ) : ShareLinkIssue

    /** 05-03 의료진 열람 동의 전 */
    public data object ConsentRequired : ShareLinkIssue

    /** 05-03에서 QR로 보여줄 항목을 모두 끔 */
    public data object NoVisibleItems : ShareLinkIssue
}
