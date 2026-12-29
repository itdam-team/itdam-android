package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.InputDraftRepository

/**
 * mock 저장소를 쓸 때의 로그인
 * Google · 카카오 · Apple 어느 쪽이든 토큰을 확인하지 않고 같은 가짜 계정으로 로그인
 */
public class FakeAuthRepository(
    private val account: FakeAccount,
    private val inputDraftRepository: InputDraftRepository,
) : AuthRepository {
    override suspend fun currentStage(): ApiResult<SignupStage> = ApiResult.Success(account.currentStage)

    /** 가짜 계정은 앱을 다시 열면 로그인 전으로 돌아가므로, 되살아난 화면이 닫히지 않도록 항상 있다고 봄 */
    override suspend fun hasStoredLogin(): Boolean = true

    override suspend fun login(
        provider: LoginProvider,
        providerToken: String,
    ): ApiResult<SignupStage> {
        account.isLoggedIn = true
        return ApiResult.Success(account.accountStage)
    }

    override suspend fun logout(): ApiResult<Unit> {
        account.isLoggedIn = false
        inputDraftRepository.deleteAll()
        return ApiResult.Success(Unit)
    }

    override suspend fun withdraw(): ApiResult<Unit> {
        account.reset()
        inputDraftRepository.deleteAll()
        return ApiResult.Success(Unit)
    }
}
