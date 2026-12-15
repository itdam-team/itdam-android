package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.SignupStage

/** 로그인과 가입 단계 조회 */
public interface AuthRepository {
    /** 앱을 열 때 지금 가입 단계 조회, 로그인 전이면 [SignupStage.NOT_LOGGED_IN] */
    public suspend fun currentStage(): ApiResult<SignupStage>

    /** 계정 인증이 끝난 뒤 로그인 처리, 그 계정의 가입 단계를 돌려줌 */
    public suspend fun login(provider: LoginProvider): ApiResult<SignupStage>
}
