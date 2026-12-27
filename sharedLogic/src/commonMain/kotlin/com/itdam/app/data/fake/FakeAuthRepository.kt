package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.AuthRepository

/**
 * mock 저장소를 쓸 때의 로그인
 * Google · 카카오 · Apple 어느 쪽이든 토큰을 확인하지 않고 같은 가짜 계정으로 로그인
 */
public class FakeAuthRepository(
    private val account: FakeAccount,
) : AuthRepository {
    override suspend fun currentStage(): ApiResult<SignupStage> = ApiResult.Success(account.currentStage)

    override suspend fun login(
        provider: LoginProvider,
        providerToken: String,
    ): ApiResult<SignupStage> {
        account.isLoggedIn = true
        return ApiResult.Success(account.accountStage)
    }

    override suspend fun logout(): ApiResult<Unit> {
        account.isLoggedIn = false
        return ApiResult.Success(Unit)
    }

    override suspend fun withdraw(): ApiResult<Unit> {
        account.reset()
        return ApiResult.Success(Unit)
    }
}
