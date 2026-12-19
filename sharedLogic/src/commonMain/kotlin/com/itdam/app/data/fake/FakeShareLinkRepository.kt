package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.domain.model.ShareLink
import com.itdam.app.domain.model.ShareLinkIssue
import com.itdam.app.domain.repository.ShareLinkRepository
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes

/**
 * 가짜 열람 링크 저장소, API 명세 v0.3.1 `/share-links` 예시 형식의 주소를 발급
 * 열람 동의한 상태로 시작
 * 임시 - 열람 링크 API 배포되면 교체
 *
 * @param hasDoctorViewConsent 05-03 의료진 열람 동의 여부
 * @param hasVisibleItems 05-03에서 QR로 보여줄 항목이 하나라도 켜져 있는지
 */
public class FakeShareLinkRepository(
    private val timeProvider: TimeProvider,
    private val random: Random = Random.Default,
    public var hasDoctorViewConsent: Boolean = true,
    public var hasVisibleItems: Boolean = true,
) : ShareLinkRepository {
    override suspend fun issueShareLink(): ApiResult<ShareLinkIssue> {
        val issue =
            when {
                !hasDoctorViewConsent -> {
                    ShareLinkIssue.ConsentRequired
                }

                !hasVisibleItems -> {
                    ShareLinkIssue.NoVisibleItems
                }

                else -> {
                    val token = (1..TOKEN_LENGTH).map { TOKEN_CHARACTERS[random.nextInt(TOKEN_CHARACTERS.length)] }.joinToString("")
                    ShareLinkIssue.Issued(
                        ShareLink(url = "$SAMPLE_URL_PREFIX$token", expiresAt = timeProvider.now() + LINK_TTL_MINUTES.minutes),
                    )
                }
            }
        return ApiResult.Success(issue)
    }
}

// API 명세 v0.3.1 예시 주소, 웹 레포트 도메인이 정해지지 않아 열리지 않는 주소
private const val SAMPLE_URL_PREFIX = "https://itdam.example/r/"

// API 명세 v0.3.1 열람 토큰 길이 43자 (URL에 쓰는 글자)
private const val TOKEN_LENGTH = 43
private const val TOKEN_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

// 임시 - QR 유효 시간 정해지면 교체, 화면정의서 03-06 · 05-03의 10분
private const val LINK_TTL_MINUTES = 10
