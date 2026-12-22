package com.itdam.app.feature.medication

import android.content.Context
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** 약봉투 촬영에 쓰는 뒤쪽 카메라, 찍은 사진은 파일이나 갤러리에 저장하지 않고 메모리로만 받음 */
internal class EnvelopeCamera {
    private val imageCapture =
        ImageCapture
            .Builder()
            // 작은 글자를 읽어야 해 속도보다 화질을 우선
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .build()
    private val preview =
        Preview.Builder().build().apply { setSurfaceProvider { request -> surfaceRequest = request } }

    /** 카메라 화면을 그릴 자리, 카메라가 켜지기 전이면 null */
    var surfaceRequest: SurfaceRequest? by mutableStateOf(null)
        private set

    /** 뒤쪽 카메라가 없거나 켜지 못했는지 */
    var isUnavailable: Boolean by mutableStateOf(false)
        private set

    /** 화면이 보이는 동안 카메라를 켜 두고, 이 함수를 부른 코루틴이 끝나면 끔 */
    suspend fun run(
        context: Context,
        lifecycleOwner: LifecycleOwner,
    ) {
        val provider =
            try {
                ProcessCameraProvider.awaitInstance(context).also { provider ->
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 카메라가 없는 기기나 다른 앱이 막은 경우, 앨범에서 고르기는 그대로 쓸 수 있음
                isUnavailable = true
                return
            }
        isUnavailable = false
        try {
            awaitCancellation()
        } finally {
            provider.unbind(preview, imageCapture)
            surfaceRequest = null
        }
    }

    /** 사진 한 장을 찍어 보낼 크기로 줄임, 화면이 회전해도 이어지므로 [context]는 앱 Context */
    suspend fun takePicture(context: Context): EnvelopePreparation {
        val image =
            try {
                capture(context)
            } catch (e: ImageCaptureException) {
                return if (e.imageCaptureError == ImageCapture.ERROR_CAMERA_CLOSED) {
                    EnvelopePreparation.Interrupted
                } else {
                    EnvelopePreparation.Failed
                }
            }
        return image
            .use { encodeEnvelopeImage(bitmap = it.toBitmap(), rotationDegrees = it.imageInfo.rotationDegrees) }
            .toPreparation()
    }

    private suspend fun capture(context: Context): ImageProxy =
        suspendCancellableCoroutine { continuation ->
            imageCapture.takePicture(
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        // 기다리던 화면이 사라졌으면 사진을 바로 버림
                        if (continuation.isActive) continuation.resume(image) else image.close()
                    }

                    override fun onError(exception: ImageCaptureException) {
                        if (continuation.isActive) continuation.resumeWithException(exception)
                    }
                },
            )
        }
}

/** 카메라를 켜고 화면이 사라지면 끄는 [EnvelopeCamera] */
@Composable
internal fun rememberEnvelopeCamera(isEnabled: Boolean): EnvelopeCamera {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val camera = remember { EnvelopeCamera() }
    LaunchedEffect(isEnabled, lifecycleOwner) {
        if (isEnabled) camera.run(context.applicationContext, lifecycleOwner)
    }
    return camera
}

/** 카메라 화면, 켜지기 전에는 아무것도 그리지 않음 */
@Composable
internal fun EnvelopeCameraPreview(
    camera: EnvelopeCamera,
    modifier: Modifier = Modifier,
) {
    camera.surfaceRequest?.let { request -> CameraXViewfinder(surfaceRequest = request, modifier = modifier) }
}
