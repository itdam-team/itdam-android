package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.data.local.testInputDraftRepository
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.ServiceConsent
import com.itdam.app.domain.model.SignupStage
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class FakeSignupRepositoryTest {
    private val account = FakeAccount()
    private val auth = FakeAuthRepository(account, testInputDraftRepository())
    private val signup = FakeSignupRepository(account)

    @Test
    fun newAccount_movesThroughSignupStages() =
        runTest {
            assertEquals(ApiResult.Success(SignupStage.NOT_LOGGED_IN), auth.currentStage())
            assertEquals(ApiResult.Success(SignupStage.CONSENT_PENDING), auth.login(LoginProvider.KAKAO, "social-token"))

            signup.saveConsent(allAgreed, signup.getConsentDocuments().getOrNull()!!)
            assertEquals(ApiResult.Success(SignupStage.BASIC_INFO_PENDING), auth.currentStage())

            signup.saveBasicInfo(basicInfo)
            assertEquals(ApiResult.Success(SignupStage.COMPLETED), auth.currentStage())
            assertEquals(basicInfo, signup.getBasicInfo().getOrNull())
        }

    @Test
    fun debugLogout_keepsAccountStageForNextLogin() =
        runTest {
            account.changeStage(SignupStage.BASIC_INFO_PENDING)
            account.changeStage(SignupStage.NOT_LOGGED_IN)

            assertEquals(ApiResult.Success(SignupStage.NOT_LOGGED_IN), auth.currentStage())
            assertEquals(ApiResult.Success(SignupStage.BASIC_INFO_PENDING), auth.login(LoginProvider.GOOGLE, "social-token"))
        }

    @Test
    fun debugCompleted_fillsBasicInfo() =
        runTest {
            account.changeStage(SignupStage.COMPLETED)

            assertNotNull(signup.getBasicInfo().getOrNull())
        }

    private val allAgreed =
        ServiceConsent(isFourteenOrOlder = true, termsOfService = true, privacyPolicy = true, healthInformation = true)

    private val basicInfo =
        BasicInfo(
            name = "가상 이름",
            birthDate = LocalDate(year = 1980, month = 1, day = 1),
            gender = Gender.FEMALE,
            aboBloodType = null,
            rhType = null,
        )
}
