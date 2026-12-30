package com.itdam.app.feature.healthcard

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeHealthCardSharingRepository
import com.itdam.app.data.fake.FakeHealthCardSharingStore
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.HealthCardSharingSettings
import com.itdam.app.domain.repository.HealthCardSharingRepository
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HealthCardSharingViewModelTest {
    private val store = FakeHealthCardSharingStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z")))
    private val repository = FakeHealthCardSharingRepository(store)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun savedItems() = repository.getSharingSettings().getOrNull()?.visibleItems

    @Test
    fun toggle_savesRightAway() =
        runTest {
            val viewModel = HealthCardSharingViewModel(repository)

            viewModel.toggleItem(HealthCardSharingItem.BLOOD_TYPE)
            assertFalse(viewModel.uiState.value.isVisible(HealthCardSharingItem.BLOOD_TYPE))
            assertEquals(HealthCardSharingItem.entries.toSet() - HealthCardSharingItem.BLOOD_TYPE, savedItems())

            viewModel.toggleItem(HealthCardSharingItem.BLOOD_TYPE)
            assertEquals(HealthCardSharingItem.entries.toSet(), savedItems())
        }

    @Test
    fun turningEveryItemOff_showsNoVisibleItemGuide() {
        val viewModel = HealthCardSharingViewModel(repository)
        assertFalse(viewModel.uiState.value.hasNoVisibleItem)

        HealthCardSharingItem.entries.forEach { viewModel.toggleItem(it) }

        assertTrue(viewModel.uiState.value.hasNoVisibleItem)
    }

    @Test
    fun toggleFailure_restoresItemAndNotifies() =
        runTest {
            val failing =
                object : HealthCardSharingRepository by repository {
                    override suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit> =
                        ApiResult.NetworkError(IllegalStateException())
                }
            val viewModel = HealthCardSharingViewModel(failing)

            viewModel.toggleItem(HealthCardSharingItem.MEDICATIONS)

            assertEquals(HealthCardSharingEvent.SaveFailed, viewModel.events.first())
            assertTrue(viewModel.uiState.value.isVisible(HealthCardSharingItem.MEDICATIONS))
            assertTrue(viewModel.uiState.value.canToggle)
        }

    @Test
    fun toggleFailureAfterServerSaved_showsServerValue() =
        runTest {
            store.visibleItems = setOf(HealthCardSharingItem.MEDICATIONS)
            // 저장은 했지만 응답을 전하지 못하는 저장소
            val losing =
                object : HealthCardSharingRepository by repository {
                    override suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit> {
                        repository.saveVisibleItems(items)
                        return ApiResult.NetworkError(IllegalStateException())
                    }
                }
            val viewModel = HealthCardSharingViewModel(losing)

            viewModel.toggleItem(HealthCardSharingItem.DISEASES)

            assertEquals(HealthCardSharingEvent.SaveFailed, viewModel.events.first())
            // 서버에서는 공개된 항목이라 꺼진 것으로 보이면 안 됨
            assertTrue(viewModel.uiState.value.isVisible(HealthCardSharingItem.DISEASES))
        }

    @Test
    fun toggleAfterWithdrawnElsewhere_showsConsentGuide() =
        runTest {
            val rejecting =
                object : HealthCardSharingRepository by repository {
                    override suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit> =
                        ApiResult.ServerError(ApiError("DOCTOR_VIEW_CONSENT_REQUIRED", ""), httpStatus = 409)
                }
            val viewModel = HealthCardSharingViewModel(rejecting)
            store.withdraw()

            viewModel.toggleItem(HealthCardSharingItem.DISEASES)

            assertEquals(HealthCardSharingEvent.SaveFailed, viewModel.events.first())
            assertFalse(viewModel.uiState.value.isConsented)
        }

    @Test
    fun toggleDuringRefresh_isNotOverwrittenByLateResult() =
        runTest {
            val lateRefresh = CompletableDeferred<Unit>()
            var isFirstSave = true
            var loadCount = 0
            val flaky =
                object : HealthCardSharingRepository by repository {
                    override suspend fun getSharingSettings(): ApiResult<HealthCardSharingSettings> {
                        val settings = repository.getSharingSettings()
                        if (loadCount++ > 0) lateRefresh.await()
                        return settings
                    }

                    override suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit> {
                        if (!isFirstSave) return repository.saveVisibleItems(items)
                        isFirstSave = false
                        return ApiResult.NetworkError(IllegalStateException())
                    }
                }
            val viewModel = HealthCardSharingViewModel(flaky)
            viewModel.toggleItem(HealthCardSharingItem.DISEASES)

            // 실패 뒤의 조회가 끝나기 전에 다시 끔
            viewModel.toggleItem(HealthCardSharingItem.DISEASES)
            lateRefresh.complete(Unit)

            assertFalse(viewModel.uiState.value.isVisible(HealthCardSharingItem.DISEASES))
            assertEquals(HealthCardSharingItem.entries.toSet() - HealthCardSharingItem.DISEASES, savedItems())
        }

    @Test
    fun consentGuide_tellsViewableTimeOnlyWhenKnown() {
        val settings =
            HealthCardSharingSettings(consentedOn = null, visibleItems = emptySet(), linkValidFor = 10.minutes, viewableFor = null)

        assertEquals("QR을 찍은 의료진이 켜 둔 항목을 볼 수 있어요. QR은 10분 안에 찍어야 해요.", consentGuide(settings))
        assertEquals(
            "QR을 찍은 의료진이 켜 둔 항목을 볼 수 있어요. QR은 10분 안에 찍어야 하고, 연 페이지는 30분 동안 열려요.",
            consentGuide(settings.copy(viewableFor = 30.minutes)),
        )
    }

    @Test
    fun whileSaving_keepsLaterTogglesAndBlocksOthers() =
        runTest {
            val response = CompletableDeferred<Unit>()
            val savedItems = mutableListOf<Set<HealthCardSharingItem>>()
            // 저장 요청의 응답이 늦는 저장소
            val slow =
                object : HealthCardSharingRepository by repository {
                    override suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit> {
                        savedItems += items
                        response.await()
                        return repository.saveVisibleItems(items)
                    }
                }
            val viewModel = HealthCardSharingViewModel(slow)
            viewModel.toggleItem(HealthCardSharingItem.MEDICATIONS)

            // 저장 중에 누른 것도 바로 반영
            viewModel.toggleItem(HealthCardSharingItem.DISEASES)
            viewModel.toggleItem(HealthCardSharingItem.BLOOD_TYPE)
            assertFalse(viewModel.uiState.value.isVisible(HealthCardSharingItem.DISEASES))
            viewModel.requestWithdraw()
            assertFalse(viewModel.uiState.value.isWithdrawDialogOpen)
            // 참이면 화면에 머묾
            assertTrue(viewModel.requestLeave())

            response.complete(Unit)
            // 저장 중에 누른 두 개는 마지막 상태로 한 번에 저장
            val remaining = setOf(HealthCardSharingItem.DRUG_REACTIONS, HealthCardSharingItem.MEDICAL_HISTORY)
            assertEquals(listOf(HealthCardSharingItem.entries.toSet() - HealthCardSharingItem.MEDICATIONS, remaining), savedItems)
            assertEquals(remaining, savedItems())
            assertFalse(viewModel.uiState.value.isBusy)
            assertFalse(viewModel.requestLeave())
        }

    @Test
    fun withdraw_asksFirstAndDisablesToggles() =
        runTest {
            val viewModel = HealthCardSharingViewModel(repository)

            viewModel.requestWithdraw()
            assertTrue(viewModel.uiState.value.isWithdrawDialogOpen)
            viewModel.dismissWithdrawDialog()
            assertTrue(viewModel.uiState.value.isConsented)

            viewModel.requestWithdraw()
            viewModel.withdraw()
            assertFalse(viewModel.uiState.value.isWithdrawDialogOpen)
            assertFalse(viewModel.uiState.value.isConsented)
            assertNull(store.consentedOn)
            // 이 화면에 머무는 일이라 저장이 끝나면 다시 나갈 수 있음
            assertFalse(viewModel.requestLeave())

            viewModel.toggleItem(HealthCardSharingItem.MEDICATIONS)
            assertEquals(HealthCardSharingItem.entries.toSet(), savedItems())
        }

    @Test
    fun agree_savesConsentAndLeaves() =
        runTest {
            store.withdraw()
            val viewModel = HealthCardSharingViewModel(repository)
            assertFalse(viewModel.uiState.value.canToggle)

            viewModel.agree()

            assertEquals(HealthCardSharingEvent.Agreed, viewModel.events.first())
            assertEquals(
                2026,
                store.consentedOn
                    ?.year,
            )
        }

    @Test
    fun agreeingTwice_leavesOnlyOnce() =
        runTest(UnconfinedTestDispatcher()) {
            store.withdraw()
            val response = CompletableDeferred<Unit>()
            var agreeCount = 0
            // 동의 요청의 응답이 늦는 저장소
            val slow =
                object : HealthCardSharingRepository by repository {
                    override suspend fun agreeToDoctorView(documentVersion: String): ApiResult<ConsentSaveResult> {
                        agreeCount++
                        response.await()
                        return repository.agreeToDoctorView(documentVersion)
                    }
                }
            val viewModel = HealthCardSharingViewModel(slow)
            val events = mutableListOf<HealthCardSharingEvent>()
            backgroundScope.launch { viewModel.events.toList(events) }

            viewModel.agree()
            viewModel.agree()
            response.complete(Unit)
            // 저장에 성공해 화면이 넘어가는 동안 누른 것도 무시
            viewModel.agree()

            assertEquals(1, agreeCount)
            assertEquals(listOf<HealthCardSharingEvent>(HealthCardSharingEvent.Agreed), events)
            assertTrue(viewModel.requestLeave())
        }

    @Test
    fun agreeFailure_canBeTriedAgain() =
        runTest {
            store.withdraw()
            var fails = true
            val flaky =
                object : HealthCardSharingRepository by repository {
                    override suspend fun agreeToDoctorView(documentVersion: String): ApiResult<ConsentSaveResult> =
                        if (fails) ApiResult.NetworkError(IllegalStateException()) else repository.agreeToDoctorView(documentVersion)
                }
            val viewModel = HealthCardSharingViewModel(flaky)

            viewModel.agree()
            assertEquals(HealthCardSharingEvent.SaveFailed, viewModel.events.first())
            assertFalse(viewModel.requestLeave())

            fails = false
            viewModel.agree()
            assertEquals(HealthCardSharingEvent.Agreed, viewModel.events.first())
        }

    /** 문서 버전이 바뀔 수 있는 저장소, 지금 버전이 아니면 서버처럼 저장하지 않음 */
    private inner class VersionedRepository : HealthCardSharingRepository by repository {
        var currentVersion: String? = "v1"
        val agreedVersions = mutableListOf<String>()

        override suspend fun getConsentDocumentVersion(): ApiResult<String> =
            currentVersion?.let { ApiResult.Success(it) } ?: ApiResult.NetworkError(IllegalStateException())

        override suspend fun agreeToDoctorView(documentVersion: String): ApiResult<ConsentSaveResult> {
            if (documentVersion != currentVersion) return ApiResult.Success(ConsentSaveResult.DOCUMENTS_CHANGED)
            agreedVersions += documentVersion
            return repository.agreeToDoctorView(documentVersion)
        }
    }

    @Test
    fun documentChangedWhileOpen_isNotAgreedUntilPressedAgain() =
        runTest {
            store.withdraw()
            val versioned = VersionedRepository()
            val viewModel = HealthCardSharingViewModel(versioned)
            versioned.currentVersion = "v2"

            viewModel.agree()
            assertEquals(HealthCardSharingEvent.DocumentsChanged, viewModel.events.first())
            assertFalse(viewModel.uiState.value.isConsented)
            assertTrue(versioned.agreedVersions.isEmpty())

            viewModel.agree()
            assertEquals(HealthCardSharingEvent.Agreed, viewModel.events.first())
            assertEquals(listOf("v2"), versioned.agreedVersions)
        }

    @Test
    fun documentNotLoadedOnEntry_isReadWhenAgreeing() =
        runTest {
            store.withdraw()
            val versioned = VersionedRepository().apply { currentVersion = null }
            val viewModel = HealthCardSharingViewModel(versioned)
            assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)

            viewModel.agree()
            assertEquals(HealthCardSharingEvent.SaveFailed, viewModel.events.first())

            versioned.currentVersion = "v1"
            viewModel.agree()
            assertEquals(HealthCardSharingEvent.Agreed, viewModel.events.first())
        }

    @Test
    fun consentChangeWithLostResponse_showsServerState() =
        runTest {
            // 저장은 하지만 응답을 전하지 못하는 저장소
            val losing =
                object : HealthCardSharingRepository by repository {
                    override suspend fun agreeToDoctorView(documentVersion: String): ApiResult<ConsentSaveResult> {
                        repository.agreeToDoctorView(documentVersion)
                        return ApiResult.NetworkError(IllegalStateException())
                    }

                    override suspend fun withdrawDoctorViewConsent(): ApiResult<Unit> {
                        repository.withdrawDoctorViewConsent()
                        return ApiResult.NetworkError(IllegalStateException())
                    }
                }
            val viewModel = HealthCardSharingViewModel(losing)

            viewModel.withdraw()
            assertEquals(HealthCardSharingEvent.SaveFailed, viewModel.events.first())
            assertFalse(viewModel.uiState.value.isConsented)

            viewModel.agree()
            assertEquals(HealthCardSharingEvent.SaveFailed, viewModel.events.first())
            assertTrue(viewModel.uiState.value.isConsented)
            assertFalse(viewModel.requestLeave())
        }

    @Test
    fun whenServerValueCannotBeRead_restoresLastSavedItems() =
        runTest {
            var isConnected = true
            val firstResponse = CompletableDeferred<Unit>()
            val disconnecting =
                object : HealthCardSharingRepository by repository {
                    override suspend fun getSharingSettings(): ApiResult<HealthCardSharingSettings> =
                        if (isConnected) repository.getSharingSettings() else ApiResult.NetworkError(IllegalStateException())

                    override suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit> {
                        if (!isConnected) return ApiResult.NetworkError(IllegalStateException())
                        firstResponse.await()
                        isConnected = false
                        return repository.saveVisibleItems(items)
                    }
                }
            val viewModel = HealthCardSharingViewModel(disconnecting)

            // 첫 항목은 저장되고, 이어서 누른 항목부터 연결이 끊김
            viewModel.toggleItem(HealthCardSharingItem.MEDICATIONS)
            viewModel.toggleItem(HealthCardSharingItem.DISEASES)
            firstResponse.complete(Unit)

            assertEquals(HealthCardSharingEvent.SaveFailed, viewModel.events.first())
            assertFalse(viewModel.uiState.value.isVisible(HealthCardSharingItem.MEDICATIONS))
            assertTrue(viewModel.uiState.value.isVisible(HealthCardSharingItem.DISEASES))
            assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
        }

    @Test
    fun loadFailure_showsRetryAndRecovers() {
        var fails = true
        val flaky =
            object : HealthCardSharingRepository by repository {
                override suspend fun getSharingSettings() =
                    if (fails) ApiResult.NetworkError(IllegalStateException()) else repository.getSharingSettings()
            }
        val viewModel = HealthCardSharingViewModel(flaky)
        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)

        fails = false
        viewModel.load()
        assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
    }
}
