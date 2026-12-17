package com.itdam.app.data.fake

import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.MedicationCheckRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.repository.VisitRepository
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * 가짜 저장소 등록 목록, 저장소들이 같은 가짜 계정을 보도록 하나씩만 생성
 * 임시 - API 명세 확정되면 실제 저장소 모듈로 교체
 */
public val fakeDataModule: Module =
    module {
        single { FakeAccount() }
        single<AuthRepository> { FakeAuthRepository(account = get()) }
        single<SignupRepository> { FakeSignupRepository(account = get()) }
        single<QuestionnaireRepository> { FakeQuestionnaireRepository() }
        single<MedicationBundleRepository> { FakeMedicationBundleRepository() }
        single<VisitRepository> { FakeVisitRepository(timeProvider = get()) }
        single<MedicationCheckRepository> { FakeMedicationCheckRepository(timeProvider = get()) }
    }
