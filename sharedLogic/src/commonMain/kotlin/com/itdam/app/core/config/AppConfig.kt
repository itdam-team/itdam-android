package com.itdam.app.core.config

/**
 * 앱 실행 환경 값. 값은 플랫폼 앱(androidApp의 BuildConfig 등)에서 주입한다.
 *
 * @param baseUrl 백엔드 주소. 비어 있으면 요청마다 전체 URL을 써야 한다.
 * @param useMock true면 실제 서버 대신 가짜 데이터를 쓴다.
 * @param enableNetworkLog true면 요청·응답의 URL과 헤더만 로그로 남긴다. debug 빌드에서만 켠다.
 */
public data class AppConfig(
    public val baseUrl: String,
    public val useMock: Boolean,
    public val enableNetworkLog: Boolean = false,
)
