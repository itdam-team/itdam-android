package com.itdam.app.data

import com.itdam.app.core.auth.AccountIdProvider
import com.itdam.app.core.auth.TokenAccountIdProvider
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.di.DraftStorage
import com.itdam.app.core.di.UnauthenticatedClient
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeAuthRepository
import com.itdam.app.data.fake.FakeDrugSearchRepository
import com.itdam.app.data.fake.FakeEnvelopeReadRepository
import com.itdam.app.data.fake.FakeHealthCardRepository
import com.itdam.app.data.fake.FakeHealthCardSharingRepository
import com.itdam.app.data.fake.FakeHealthCardSharingStore
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationCheckRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeNotificationRepository
import com.itdam.app.data.fake.FakePushTokenRepository
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.data.fake.FakeShareLinkRepository
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.data.fake.ResettableFakeData
import com.itdam.app.data.local.SecureInputDraftRepository
import com.itdam.app.data.remote.RemoteAuthRepository
import com.itdam.app.data.remote.RemoteDrugSearchRepository
import com.itdam.app.data.remote.RemoteHealthCardRepository
import com.itdam.app.data.remote.RemoteHealthCardSharingRepository
import com.itdam.app.data.remote.RemoteMedicationBundleRepository
import com.itdam.app.data.remote.RemoteMedicationCheckRepository
import com.itdam.app.data.remote.RemoteNotificationRepository
import com.itdam.app.data.remote.RemotePushTokenRepository
import com.itdam.app.data.remote.RemoteQuestionnaireRepository
import com.itdam.app.data.remote.RemoteShareLinkRepository
import com.itdam.app.data.remote.RemoteSignupRepository
import com.itdam.app.data.remote.RemoteVisitRepository
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.DrugSearchRepository
import com.itdam.app.domain.repository.EnvelopeReadRepository
import com.itdam.app.domain.repository.HealthCardRepository
import com.itdam.app.domain.repository.HealthCardSharingRepository
import com.itdam.app.domain.repository.InputDraftRepository
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.MedicationCheckRepository
import com.itdam.app.domain.repository.NotificationRepository
import com.itdam.app.domain.repository.PushTokenRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.ShareLinkRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.module

/**
 * 저장소 등록 목록, 기능마다 [AppConfig.useMock]에 따라 mock 저장소와 서버 저장소 중 하나를 등록
 * 서버 저장소가 아직 없는 기능은 설정과 상관없이 mock 저장소 사용
 */
public fun dataModule(config: AppConfig): Module =
    module {
        // mock 저장소들이 같은 가짜 계정을 보도록 하나만 생성
        single { FakeAccount().apply { onReset = { resetFakeData() } } }
        // 등록한 약이 홈 · 복약 기록 · 문진 답에도 반영되도록 mock 저장소들이 같은 약 묶음을 봄
        single { FakeMedicationStore(timeProvider = get()) }
        // 공개 설정에서 바꾼 동의와 항목이 QR 발급에도 반영되도록 두 mock 저장소가 같은 값을 봄
        single { FakeHealthCardSharingStore(timeProvider = get()) }

        repository<AuthRepository>(
            config,
            mock = { FakeAuthRepository(account = get(), inputDraftRepository = get()) },
            remote = {
                RemoteAuthRepository(
                    client = get(),
                    unauthenticatedClient = get(UnauthenticatedClient),
                    tokenStore = get(),
                    deviceIdStore = get(),
                    inputDraftRepository = get(),
                )
            },
        )
        repository<SignupRepository>(
            config,
            mock = { FakeSignupRepository(account = get()) },
            remote = { RemoteSignupRepository(client = get()) },
        )
        repository<QuestionnaireRepository>(
            config,
            mock = { FakeQuestionnaireRepository(medicationStore = get()) },
            remote = { RemoteQuestionnaireRepository(client = get()) },
        )
        repository<MedicationBundleRepository>(
            config,
            mock = { FakeMedicationBundleRepository(store = get()) },
            remote = { RemoteMedicationBundleRepository(client = get()) },
        )
        repository<VisitRepository>(
            config,
            mock = { FakeVisitRepository(timeProvider = get()) },
            remote = { RemoteVisitRepository(client = get(), timeProvider = get()) },
        )
        repository<MedicationCheckRepository>(
            config,
            mock = { FakeMedicationCheckRepository(store = get()) },
            remote = { RemoteMedicationCheckRepository(client = get()) },
        )
        repository<DrugSearchRepository>(
            config,
            mock = { FakeDrugSearchRepository() },
            remote = { RemoteDrugSearchRepository(client = get()) },
        )
        repository<EnvelopeReadRepository>(config, mock = { FakeEnvelopeReadRepository() })
        repository<HealthCardRepository>(
            config,
            mock = {
                FakeHealthCardRepository(
                    signupRepository = get(),
                    questionnaireRepository = get(),
                    medicationBundleRepository = get(),
                    sharingStore = get(),
                    timeProvider = get(),
                )
            },
            remote = { RemoteHealthCardRepository(client = get()) },
        )
        repository<HealthCardSharingRepository>(
            config,
            mock = { FakeHealthCardSharingRepository(store = get()) },
            remote = { RemoteHealthCardSharingRepository(client = get()) },
        )
        repository<ShareLinkRepository>(
            config,
            mock = { FakeShareLinkRepository(sharingStore = get(), timeProvider = get()) },
            remote = { RemoteShareLinkRepository(client = get()) },
        )
        repository<NotificationRepository>(
            config,
            mock = { FakeNotificationRepository(timeProvider = get()) },
            remote = { RemoteNotificationRepository(client = get()) },
        )
        repository<PushTokenRepository>(
            config,
            mock = { FakePushTokenRepository() },
            remote = { RemotePushTokenRepository(client = get(), tokenStore = get(), deviceIdStore = get()) },
        )

        // 가짜 계정은 하나라 번호를 고정
        single<AccountIdProvider> {
            if (config.useMock) AccountIdProvider { FAKE_ACCOUNT_ID } else TokenAccountIdProvider(tokenStore = get(), json = get())
        }
        // 기기에만 두는 내용이라 설정과 상관없이 같은 저장소 사용
        single<InputDraftRepository> { SecureInputDraftRepository(storage = get(DraftStorage), accountIdProvider = get(), json = get()) }

        single { QuestionnaireStatusLoader(questionnaireRepository = get(), medicationBundleRepository = get()) }
    }

private const val FAKE_ACCOUNT_ID = "fake"

/** 탈퇴할 때 mock 데이터를 모두 처음 상태로 되돌림, 가상 체크는 가상 묶음으로 만들므로 묶음 뒤에 둠 */
private fun Scope.resetFakeData() {
    listOf(
        get<FakeMedicationStore>(),
        get<FakeHealthCardSharingStore>(),
        get<QuestionnaireRepository>(),
        get<VisitRepository>(),
        get<MedicationCheckRepository>(),
        get<HealthCardRepository>(),
        get<NotificationRepository>(),
    ).forEach { (it as? ResettableFakeData)?.reset() }
}

/** 저장소 하나 등록, [remote]가 없으면 설정과 상관없이 [mock] 사용 */
internal inline fun <reified T : Any> Module.repository(
    config: AppConfig,
    noinline mock: Scope.() -> T,
    noinline remote: (Scope.() -> T)? = null,
) {
    single<T> { if (config.useMock || remote == null) mock() else remote() }
}
