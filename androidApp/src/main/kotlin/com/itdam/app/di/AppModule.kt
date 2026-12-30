package com.itdam.app.di

import com.itdam.app.BuildConfig
import com.itdam.app.core.config.AppConfig
import com.itdam.app.feature.draft.InputDraftSaver
import com.itdam.app.feature.healthcard.HealthCardSharingViewModel
import com.itdam.app.feature.healthcard.HealthCardViewModel
import com.itdam.app.feature.home.HomeViewModel
import com.itdam.app.feature.medication.DrugSearchViewModel
import com.itdam.app.feature.medication.EnvelopeCaptureViewModel
import com.itdam.app.feature.medication.MedicationCheckSaver
import com.itdam.app.feature.medication.MedicationConfirmViewModel
import com.itdam.app.feature.medication.MedicationListViewModel
import com.itdam.app.feature.medication.MedicationRecordViewModel
import com.itdam.app.feature.medication.MedicationRegisterViewModel
import com.itdam.app.feature.questionnaire.CurrentMedicationViewModel
import com.itdam.app.feature.questionnaire.DiagnosedDiseaseViewModel
import com.itdam.app.feature.questionnaire.DiseaseRecordViewModel
import com.itdam.app.feature.questionnaire.DrugReactionViewModel
import com.itdam.app.feature.questionnaire.HospitalizationViewModel
import com.itdam.app.feature.questionnaire.MedicalDeviceViewModel
import com.itdam.app.feature.questionnaire.QuestionnaireChecklistViewModel
import com.itdam.app.feature.questionnaire.QuestionnaireStepDoneViewModel
import com.itdam.app.feature.questionnaire.SurgeryViewModel
import com.itdam.app.feature.settings.BasicInfoEditViewModel
import com.itdam.app.feature.settings.NotificationSettingsViewModel
import com.itdam.app.feature.settings.NotificationsViewModel
import com.itdam.app.feature.signup.BasicInfoViewModel
import com.itdam.app.feature.signup.LoginViewModel
import com.itdam.app.feature.signup.ServiceConsentViewModel
import com.itdam.app.feature.signup.TermsFullTextSheetViewModel
import com.itdam.app.feature.signup.TermsFullTextViewModel
import com.itdam.app.feature.signup.pageUrl
import com.itdam.app.feature.visit.CheatSheetViewModel
import com.itdam.app.feature.visit.QrShortcutViewModel
import com.itdam.app.feature.visit.VisitConfirmViewModel
import com.itdam.app.feature.visit.VisitListViewModel
import com.itdam.app.feature.visit.VisitScheduleDoneViewModel
import com.itdam.app.feature.visit.VisitScheduleInputViewModel
import com.itdam.app.feature.visit.VisitSelectViewModel
import com.itdam.app.feature.visit.VisitSummaryViewModel
import com.itdam.app.platform.CurrentActivityHolder
import com.itdam.app.platform.FakeSocialTokenProvider
import com.itdam.app.platform.GoogleTokenClient
import com.itdam.app.platform.KakaoTokenClient
import com.itdam.app.platform.NetworkStatus
import com.itdam.app.platform.NotificationPermission
import com.itdam.app.platform.OpenedPush
import com.itdam.app.platform.PushNotifier
import com.itdam.app.platform.PushTokenRegistrar
import com.itdam.app.platform.SdkSocialTokenProvider
import com.itdam.app.platform.SocialTokenProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** androidApp 쪽 등록 목록, 화면이 생기면 ViewModel과 저장소를 여기에 등록 */
internal val appModule: Module =
    module {
        single { CurrentActivityHolder() }
        single { NetworkStatus(context = androidContext()) }
        single { GoogleTokenClient(webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID, activityHolder = get(), networkStatus = get()) }
        single { KakaoTokenClient(isKakaoReady = BuildConfig.KAKAO_NATIVE_APP_KEY.isNotEmpty(), activityHolder = get()) }
        single<SocialTokenProvider> {
            if (get<AppConfig>().useMock) {
                FakeSocialTokenProvider()
            } else {
                SdkSocialTokenProvider(googleTokenClient = get(), kakaoTokenClient = get())
            }
        }
        single { OpenedPush() }
        single { NotificationPermission(context = androidContext()) }
        single { PushNotifier(context = androidContext()) }
        single {
            PushTokenRegistrar(
                isEnabled = !get<AppConfig>().useMock,
                pushTokenRepository = get(),
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            )
        }

        viewModelOf(::LoginViewModel)
        viewModelOf(::ServiceConsentViewModel)
        viewModel { TermsFullTextViewModel(pageUrlOf = { it.pageUrl }) }
        viewModel { TermsFullTextSheetViewModel(pageUrlOf = { it.pageUrl }) }
        viewModelOf(::BasicInfoViewModel)
        viewModelOf(::BasicInfoEditViewModel)
        viewModelOf(::NotificationSettingsViewModel)
        viewModelOf(::NotificationsViewModel)
        viewModelOf(::QuestionnaireChecklistViewModel)
        viewModelOf(::QuestionnaireStepDoneViewModel)
        viewModelOf(::DiagnosedDiseaseViewModel)
        viewModelOf(::DiseaseRecordViewModel)
        viewModelOf(::DrugReactionViewModel)
        viewModelOf(::SurgeryViewModel)
        viewModelOf(::HospitalizationViewModel)
        viewModelOf(::MedicalDeviceViewModel)
        viewModelOf(::CurrentMedicationViewModel)
        viewModelOf(::HealthCardSharingViewModel)
        viewModelOf(::HealthCardViewModel)
        // 홈과 복약 기록이 같은 저장 차례를 쓰고, 화면을 떠나도 저장이 이어지도록 앱에 하나만 둠
        single {
            MedicationCheckSaver(
                medicationCheckRepository = get(),
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            )
        }
        // 화면을 떠나도 적던 내용을 끝까지 쓰고 지우도록 앱에 하나만 둠
        single { InputDraftSaver(inputDraftRepository = get(), scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)) }
        viewModelOf(::HomeViewModel)
        viewModelOf(::MedicationRecordViewModel)
        viewModelOf(::MedicationListViewModel)
        viewModelOf(::DrugSearchViewModel)
        viewModelOf(::EnvelopeCaptureViewModel)
        viewModelOf(::MedicationRegisterViewModel)
        viewModelOf(::VisitListViewModel)
        viewModelOf(::VisitSelectViewModel)
        viewModelOf(::VisitConfirmViewModel)
        viewModelOf(::QrShortcutViewModel)
        viewModel { params ->
            MedicationConfirmViewModel(
                bundleName = params[0],
                editingBundleId = params[1],
                envelope = params[2],
                resumesDraft = params[3],
                medicationBundleRepository = get(),
                inputDraftSaver = get(),
                timeProvider = get(),
            )
        }
        viewModel { params -> VisitScheduleDoneViewModel(visitId = params.get(), visitRepository = get()) }
        viewModel { params ->
            CheatSheetViewModel(visitId = params[0], isWritingAhead = params[1], visitRepository = get(), inputDraftSaver = get())
        }
        viewModel { params ->
            VisitSummaryViewModel(visitId = params.get(), visitRepository = get(), timeProvider = get(), inputDraftSaver = get())
        }
        viewModel { params ->
            VisitScheduleInputViewModel(
                editingVisitId = params.getOrNull(),
                visitRepository = get(),
                timeProvider = get(),
                inputDraftSaver = get(),
            )
        }
    }
