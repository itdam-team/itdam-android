package com.itdam.app.feature.medication

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeEnvelopeReadRepository
import com.itdam.app.domain.model.EnvelopeReading
import com.itdam.app.domain.repository.EnvelopeReadRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class EnvelopeCaptureViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val image = EnvelopeImage(ByteArray(1))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: EnvelopeReadRepository = FakeEnvelopeReadRepository()) =
        EnvelopeCaptureViewModel(envelopeReadRepository = repository, timeProvider = timeProvider)

    private fun EnvelopeCaptureViewModel.capture(image: EnvelopeImage? = this@EnvelopeCaptureViewModelTest.image) {
        capture { image.toPreparation() }
    }

    private val EnvelopeCaptureViewModel.step: EnvelopeCaptureStep
        get() = uiState.value.step

    @Test
    fun capture_readsThenHandsOverEnvelope() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            val preparation = CompletableDeferred<EnvelopePreparation>()
            viewModel.capture { preparation.await() }
            assertEquals(EnvelopeCaptureStep.Preparing, viewModel.step)
            // 준비하는 동안 다시 누른 것은 받지 않음
            viewModel.capture { error("준비하는 동안에는 실행되지 않음") }

            preparation.complete(EnvelopePreparation.Prepared(image))
            assertEquals(image, assertIs<EnvelopeCaptureStep.Reading>(viewModel.step).image)

            val envelope = assertIs<EnvelopeCaptureEvent.Read>(viewModel.events.first()).envelope
            assertEquals(3, envelope.reading.medications.size)
            assertEquals(LocalDate(2026, 12, 22), envelope.capturedOn)
        }

    @Test
    fun screenRecreatedWhilePreparing_keepsPreparingAndReads() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            val preparation = CompletableDeferred<EnvelopePreparation>()
            val screenScope = CoroutineScope(dispatcher)
            screenScope.launch { viewModel.capture { preparation.await() } }

            // 화면이 회전해 처음 누른 화면이 사라짐
            screenScope.cancel()
            assertEquals(EnvelopeCaptureStep.Preparing, viewModel.step)
            preparation.complete(EnvelopePreparation.Prepared(image))

            assertEquals(image, assertIs<EnvelopeCaptureStep.Reading>(viewModel.step).image)
            assertIs<EnvelopeCaptureEvent.Read>(viewModel.events.first())
        }

    @Test
    fun interruptedCapture_returnsToCameraAndAllowsRetake() {
        val viewModel = viewModel()

        viewModel.capture { EnvelopePreparation.Interrupted }
        assertEquals(EnvelopeCaptureStep.Ready, viewModel.step)

        viewModel.capture()
        assertIs<EnvelopeCaptureStep.Reading>(viewModel.step)
    }

    @Test
    fun unreadableImage_failsAndAllowsRetake() =
        runTest(dispatcher) {
            val viewModel = viewModel(FakeEnvelopeReadRepository(readTime = 0.seconds, isFailing = true))

            viewModel.capture()
            assertEquals(image, assertIs<EnvelopeCaptureStep.Failed>(viewModel.step).image)

            viewModel.backToCamera()
            assertEquals(EnvelopeCaptureStep.Ready, viewModel.step)
            viewModel.capture { awaitCancellation() }
            assertEquals(EnvelopeCaptureStep.Preparing, viewModel.step)
        }

    @Test
    fun brokenImage_failsWithoutReading() {
        val viewModel = viewModel()

        viewModel.capture(image = null)

        assertNull(assertIs<EnvelopeCaptureStep.Failed>(viewModel.step).image)
    }

    @Test
    fun readingWithoutMedications_isFailure() =
        runTest(dispatcher) {
            val empty =
                object : EnvelopeReadRepository {
                    override suspend fun readEnvelope(
                        image: ByteArray,
                        capturedOn: LocalDate,
                    ): ApiResult<EnvelopeReading> = ApiResult.Success(EnvelopeReading(dispensingDate = null, medications = emptyList()))
                }
            val viewModel = viewModel(empty)

            viewModel.capture()

            assertIs<EnvelopeCaptureStep.Failed>(viewModel.step)
        }

    @Test
    fun cancelWhileReading_stopsReadingAndReturnsToCamera() =
        runTest(dispatcher) {
            val stopped = CompletableDeferred<Unit>()
            val waiting =
                object : EnvelopeReadRepository {
                    override suspend fun readEnvelope(
                        image: ByteArray,
                        capturedOn: LocalDate,
                    ): ApiResult<EnvelopeReading> =
                        try {
                            awaitCancellation()
                        } finally {
                            stopped.complete(Unit)
                        }
                }
            val viewModel = viewModel(waiting)
            viewModel.capture()

            viewModel.backToCamera()

            assertTrue(stopped.isCompleted)
            assertEquals(EnvelopeCaptureStep.Ready, viewModel.step)
        }

    @Test
    fun readingLongerThanThirtySeconds_isFailure() =
        runTest(dispatcher) {
            val viewModel = viewModel(FakeEnvelopeReadRepository(readTime = 40.seconds))
            viewModel.capture()

            advanceTimeBy(29.seconds)
            assertIs<EnvelopeCaptureStep.Reading>(viewModel.step)
            advanceTimeBy(2.seconds)
            runCurrent()

            assertIs<EnvelopeCaptureStep.Failed>(viewModel.step)
        }

    @Test
    fun imageSize_isReducedOnlyWhenTooLarge() {
        assertEquals(1f, scaleFor(width = 1200, height = 900))
        assertEquals(0.5f, scaleFor(width = 3000, height = MAX_IMAGE_SIDE * 2))
        assertEquals(1, sampleSizeFor(width = 3000, height = 2000))
        assertEquals(2, sampleSizeFor(width = MAX_IMAGE_SIDE * 2, height = 3000))
        assertEquals(4, sampleSizeFor(width = 9000, height = 6000))
    }
}
