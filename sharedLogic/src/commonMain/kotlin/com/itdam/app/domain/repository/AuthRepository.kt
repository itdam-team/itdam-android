package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.SignupStage

/** 로그인과 가입 단계 조회, 로그아웃과 탈퇴 */
public interface AuthRepository {
    /** 앱을 열 때 지금 가입 단계 조회, 로그인 전이면 [SignupStage.NOT_LOGGED_IN] */
    public suspend fun currentStage(): ApiResult<SignupStage>

    /** 이 기기에 보관한 로그인이 있는지 서버에 묻지 않고 확인, mock 저장소는 항상 true */
    public suspend fun hasStoredLogin(): Boolean

    /**
     * 계정 인증이 끝난 뒤 로그인 처리, 그 계정의 가입 단계를 돌려줌
     *
     * @param providerToken 인증을 마치고 받은 토큰, Google은 ID 토큰이고 카카오는 액세스 토큰
     */
    public suspend fun login(
        provider: LoginProvider,
        providerToken: String,
    ): ApiResult<SignupStage>

    /** 06-02 [로그아웃], 이 기기의 로그인만 풀고 계정의 기록은 그대로 둠 */
    public suspend fun logout(): ApiResult<Unit>

    /** 06-02 [탈퇴하기], 계정과 모든 기록을 지우고 유효한 열람 링크도 폐기 */
    public suspend fun withdraw(): ApiResult<Unit>
}
