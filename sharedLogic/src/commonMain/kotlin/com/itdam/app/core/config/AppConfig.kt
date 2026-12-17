package com.itdam.app.core.config

/**
 * 앱 실행 환경 값, 플랫폼 앱(androidApp의 BuildConfig 등)에서 주입
 *
 * @param baseUrl 백엔드 주소, 비어 있으면 요청마다 전체 URL 필요
 * @param useMock true면 모든 기능이 가짜 데이터 사용, false면 서버 저장소가 있는 기능만 서버 사용
 * @param enableNetworkLog true면 요청·응답의 URL과 헤더만 로그로 기록, debug 빌드 전용
 */
public data class AppConfig(
    public val baseUrl: String,
    public val useMock: Boolean,
    public val enableNetworkLog: Boolean = false,
)
