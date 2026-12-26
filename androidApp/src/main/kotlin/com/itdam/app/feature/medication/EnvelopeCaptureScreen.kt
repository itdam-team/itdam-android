package com.itdam.app.feature.medication

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.R
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.component.iconPressClickable
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel

/**
 * 약봉투 촬영, 네모 틀에 맞춰 찍거나 앨범에서 골라 글자를 읽음 (High fi 약봉투 촬영, 화면정의서에 번호 없음)
 * 읽는 동안과 읽지 못했을 때를 찍은 사진 위에 이어서 보여 주고, 읽으면 [onRead]
 * 카메라 권한이 꺼져 있으면 안내와 [설정 열기]를 보이고, 앨범에서 고르기는 그대로 쓸 수 있음
 */
@Composable
internal fun EnvelopeCaptureScreen(
    onRead: (CapturedEnvelope) -> Unit,
    onEnterDirectly: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EnvelopeCaptureViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    // 사진 준비는 화면이 회전해도 이어지므로 Activity 대신 앱 Context를 넘김
    val appContext = context.applicationContext
    val hasPermission = rememberCameraPermission()
    val camera = rememberEnvelopeCamera(isEnabled = hasPermission)
    val albumLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) viewModel.capture { encodeEnvelopeImage(appContext, uri).toPreparation() }
        }
    // 읽는 중이거나 실패했으면 뒤로 가기는 카메라 화면으로, 그 밖은 들어온 화면으로
    val requestBack: () -> Unit = {
        if (uiState.step is EnvelopeCaptureStep.Reading ||
            uiState.step is EnvelopeCaptureStep.Failed
        ) {
            viewModel.backToCamera()
        } else {
            onBack()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is EnvelopeCaptureEvent.Read -> onRead(event.envelope)
            }
        }
    }
    BackHandler(onBack = requestBack)
    LightSystemBarIcons()
    PortraitOnly()

    EnvelopeCaptureScreen(
        step = uiState.step,
        cameraState =
            when {
                !hasPermission -> CameraState.PermissionDenied
                camera.isUnavailable -> CameraState.Unavailable
                else -> CameraState.Available
            },
        actions =
            EnvelopeCaptureActions(
                onBack = requestBack,
                onShoot = { viewModel.capture { camera.takePicture(appContext) } },
                onOpenAlbum = { albumLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onOpenSettings = { context.openAppSettings() },
                onBackToCamera = viewModel::backToCamera,
                onEnterDirectly = onEnterDirectly,
            ),
        cameraPreview = { EnvelopeCameraPreview(camera = camera, modifier = Modifier.fillMaxSize()) },
        modifier = modifier,
    )
}

/** 촬영 자리에 무엇을 보일지 */
private enum class CameraState {
    /** 카메라 화면과 촬영 버튼 */
    Available,

    /** 권한이 꺼짐, 안내와 [설정 열기] */
    PermissionDenied,

    /** 카메라가 없거나 켜지 못함, 안내만 */
    Unavailable,
}

/** 약봉투 촬영에서 사용자가 누르는 일 묶음 */
private class EnvelopeCaptureActions(
    val onBack: () -> Unit,
    val onShoot: () -> Unit,
    val onOpenAlbum: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onBackToCamera: () -> Unit,
    val onEnterDirectly: () -> Unit,
)

/** 카메라 권한이 있는지, 처음 들어올 때 한 번 묻고 설정에서 바꾸고 돌아오면 다시 확인 */
@Composable
private fun rememberCameraPermission(): Boolean {
    val context = LocalContext.current
    var isGranted by remember { mutableStateOf(context.hasCameraPermission()) }
    var isAsked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted = it }
    LaunchedEffect(Unit) {
        if (!isGranted && !isAsked) {
            isAsked = true
            launcher.launch(Manifest.permission.CAMERA)
        }
    }
    LifecycleResumeEffect(Unit) {
        isGranted = context.hasCameraPermission()
        onPauseOrDispose {}
    }
    return isGranted
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
}

/**
 * 가로에서는 네모 틀이 화면을 채워 촬영 버튼이 밀려나므로 보이는 동안만 세로로 고정, 떠나면 풂
 * Android 16부터 태블릿처럼 큰 화면은 시스템이 고정을 무시해 가로로도 보일 수 있음
 */
@Composable
private fun PortraitOnly() {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {
            // 세로로 돌리느라 화면을 다시 만드는 중에 풀면 다시 가로로 돌아가므로, 정말 떠날 때만 풂
            if (!activity.isChangingConfigurations) activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}

/** 어두운 화면이라 보이는 동안만 상태 표시줄 아이콘을 밝게 바꾸고, 떠나면 되돌림 */
@Composable
private fun LightSystemBarIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (previous != null) controller.isAppearanceLightStatusBars = previous }
    }
}

@Composable
private fun EnvelopeCaptureScreen(
    step: EnvelopeCaptureStep,
    cameraState: CameraState,
    actions: EnvelopeCaptureActions,
    cameraPreview: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when (step) {
            EnvelopeCaptureStep.Ready, EnvelopeCaptureStep.Preparing -> {
                if (cameraState == CameraState.Available) cameraPreview()
                CameraOverlay(
                    cameraState = cameraState,
                    canShoot = step == EnvelopeCaptureStep.Ready,
                    actions = actions,
                )
            }

            is EnvelopeCaptureStep.Reading -> {
                CapturedImage(image = step.image)
                ResultOverlay(onBack = actions.onBack) {
                    CircularProgressIndicator(color = ItdamPalette.primary400)
                    ResultText(text = READING_TEXT)
                    ItdamButton(text = CANCEL, onClick = actions.onBackToCamera, type = ItdamButtonType.Secondary)
                }
            }

            is EnvelopeCaptureStep.Failed -> {
                step.image?.let { CapturedImage(image = it) }
                ResultOverlay(onBack = actions.onBack) {
                    ResultText(text = FAILED_TEXT)
                    ItdamButton(text = RETAKE, onClick = actions.onBackToCamera, modifier = Modifier.fillMaxWidth())
                    ItdamButton(
                        text = ENTER_DIRECTLY,
                        onClick = actions.onEnterDirectly,
                        type = ItdamButtonType.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** 카메라 화면 위의 안내 · 네모 틀 · 촬영 버튼, 틀 밖은 어둡게 */
@Composable
private fun CameraOverlay(
    cameraState: CameraState,
    canShoot: Boolean,
    actions: EnvelopeCaptureActions,
) {
    var frameBounds by remember { mutableStateOf(Rect.Zero) }
    val spacing = ItdamTheme.spacing
    // 글자가 커져 내용이 화면보다 길어지면 스크롤
    BoxWithConstraints(modifier = Modifier.fillMaxSize().drawBehind { drawScrimOutside(frameBounds) }.systemBarsPadding()) {
        Column(
            modifier = Modifier.heightIn(min = maxHeight).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                WhiteBackButton(onClick = actions.onBack)
                Column(modifier = Modifier.padding(horizontal = spacing.xl, vertical = spacing.md)) {
                    Text(
                        text = TITLE,
                        style = ItdamTheme.typography.semiBold20,
                        color = ItdamTheme.colors.textOnColor,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(modifier = Modifier.height(spacing.sm))
                    GuideText(text = FRAME_GUIDE)
                }
            }
            Column(modifier = Modifier.padding(horizontal = spacing.xl), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .then(if (cameraState == CameraState.Available) Modifier.aspectRatio(FRAME_ASPECT_RATIO) else Modifier)
                            .onGloballyPositioned { frameBounds = it.boundsInRoot() }
                            .drawBehind { if (cameraState == CameraState.Available) drawFrameCorners() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (cameraState !=
                        CameraState.Available
                    ) {
                        CameraBlocked(cameraState = cameraState, onOpenSettings = actions.onOpenSettings)
                    }
                }
                Spacer(modifier = Modifier.height(FrameToGuideSpacing))
                GuideText(text = LIGHT_GUIDE, textAlign = TextAlign.Center)
            }
            CaptureControls(
                showsShutter = cameraState == CameraState.Available,
                isEnabled = canShoot,
                onShoot = actions.onShoot,
                onOpenAlbum = actions.onOpenAlbum,
            )
        }
    }
}

/** 촬영할 수 없을 때 틀 자리의 안내, 권한이 꺼졌으면 [설정 열기] */
@Composable
private fun CameraBlocked(
    cameraState: CameraState,
    onOpenSettings: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg),
    ) {
        ResultText(text = if (cameraState == CameraState.PermissionDenied) PERMISSION_TEXT else UNAVAILABLE_TEXT)
        if (cameraState == CameraState.PermissionDenied) {
            ItdamButton(text = OPEN_SETTINGS, onClick = onOpenSettings, type = ItdamButtonType.Secondary)
        }
    }
}

/** 왼쪽 [앨범]과 가운데 촬영 버튼, 촬영할 수 없으면 [앨범]만 */
@Composable
private fun CaptureControls(
    showsShutter: Boolean,
    isEnabled: Boolean,
    onShoot: () -> Unit,
    onOpenAlbum: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(ItdamTheme.spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            WhitePressContent {
                Box(
                    modifier =
                        Modifier
                            .heightIn(min = MinTouchSize)
                            .widthIn(min = MinTouchSize)
                            .contentPressClickable(
                                onClick = onOpenAlbum,
                                enabled = isEnabled,
                                touchPadding = PaddingValues(horizontal = ItdamTheme.spacing.md),
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = ALBUM, style = ItdamTheme.typography.semiBold16, color = ItdamTheme.colors.textOnColor)
                }
            }
        }
        if (showsShutter) {
            Box(
                modifier =
                    Modifier
                        .size(ShutterSize)
                        .border(ShutterRingWidth, Color.White, CircleShape)
                        .padding(ShutterRingWidth * 2)
                        .clip(CircleShape)
                        .background(if (isEnabled) Color.White else GuideColor)
                        .clickable(enabled = isEnabled, role = Role.Button, onClick = onShoot)
                        .semantics { contentDescription = SHOOT_DESCRIPTION },
            )
        }
        // 촬영 버튼이 화면 가운데에 오도록 [앨범]과 같은 폭을 비움
        Spacer(modifier = Modifier.weight(1f))
    }
}

/** 찍거나 고른 사진, 화면을 채우고 어둡게 덮음 */
@Composable
private fun CapturedImage(image: EnvelopeImage) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, image) {
        value =
            withContext(Dispatchers.Default) {
                BitmapFactory.decodeByteArray(image.jpeg, 0, image.jpeg.size)?.asImageBitmap()
            }
    }
    bitmap?.let {
        Image(bitmap = it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
    }
    Box(modifier = Modifier.fillMaxSize().background(ScrimColor))
}

/** 사진 위에 놓는 읽는 중 · 실패 내용 */
@Composable
private fun ResultOverlay(
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
        WhiteBackButton(onClick = onBack)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(ItdamTheme.spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg, Alignment.CenterVertically),
        ) {
            content()
        }
    }
}

@Composable
private fun ResultText(text: String) {
    Text(
        text = text,
        style = ItdamTheme.typography.semiBold16,
        color = ItdamTheme.colors.textOnColor,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun GuideText(
    text: String,
    textAlign: TextAlign = TextAlign.Start,
) {
    Text(text = text, style = ItdamTheme.typography.medium14, color = GuideColor, textAlign = textAlign)
}

@Composable
private fun WhiteBackButton(onClick: () -> Unit) {
    WhitePressContent {
        Box(
            modifier = Modifier.padding(horizontal = ItdamTheme.spacing.xs).size(MinTouchSize).iconPressClickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = BACK_DESCRIPTION,
                tint = ItdamTheme.colors.iconOnColor,
                modifier = Modifier.size(BackIconSize),
            )
        }
    }
}

/** 어두운 카메라 화면 위의 버튼, 눌림의 기본색인 검정이 보이지 않아 글자 · 아이콘과 같은 흰색으로 표시 */
@Composable
private fun WhitePressContent(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContentColor provides ItdamTheme.colors.iconOnColor, content = content)
}

private fun DrawScope.drawScrimOutside(frame: Rect) {
    val path =
        Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            addRoundRect(RoundRect(frame, CornerRadius(FrameRadius.toPx())))
        }
    drawPath(path, ScrimColor)
}

// 네 모서리에만 둥근 꺾은 선
private fun DrawScope.drawFrameCorners() {
    val stroke = Stroke(width = FrameStrokeWidth.toPx(), cap = StrokeCap.Round)
    val arm = FrameArmLength.toPx()
    val radius = FrameRadius.toPx()
    val inset = stroke.width / 2
    val right = size.width - inset
    val bottom = size.height - inset
    listOf(
        Triple(Offset(inset, inset), 1f, 1f),
        Triple(Offset(right, inset), -1f, 1f),
        Triple(Offset(inset, bottom), 1f, -1f),
        Triple(Offset(right, bottom), -1f, -1f),
    ).forEach { (corner, x, y) ->
        val path =
            Path().apply {
                moveTo(corner.x, corner.y + y * arm)
                lineTo(corner.x, corner.y + y * radius)
                quadraticTo(corner.x, corner.y, corner.x + x * radius, corner.y)
                lineTo(corner.x + x * arm, corner.y)
            }
        drawPath(path, FrameColor, style = stroke)
    }
}

private const val TITLE = "약봉투 촬영하기"
private const val FRAME_GUIDE = "네모 영역에 꽉 차게 맞춰 주세요"
private const val LIGHT_GUIDE = "빛이 반사되지 않도록 방향을 조정해주세요.\n어두운 바닥에서 촬영하세요."
private const val PERMISSION_TEXT = "휴대폰 설정에서 카메라를 허용해야 촬영할 수 있어요"
private const val OPEN_SETTINGS = "설정 열기"
private const val FAILED_TEXT = "글자를 읽지 못했어요"
private const val RETAKE = "다시 촬영하기"
private const val ENTER_DIRECTLY = "직접 입력"
private const val CANCEL = "취소"
private const val BACK_DESCRIPTION = "뒤로"

// 임시 - 화면정의서와 High fi에 문구 없음, 문구 확정되면 교체
private const val READING_TEXT = "약봉투를 읽고 있어요"
private const val UNAVAILABLE_TEXT = "카메라를 켤 수 없어요. 앨범에서 골라 주세요"
private const val ALBUM = "앨범"
private const val SHOOT_DESCRIPTION = "촬영"

// High fi 틀 354 × 273 · 선 5 · 모서리 8 · 꺾은 선 길이 32.5
private const val FRAME_ASPECT_RATIO = 354f / 273f
private val FrameStrokeWidth = 5.dp
private val FrameRadius = 8.dp
private val FrameArmLength = 32.dp
private val FrameToGuideSpacing = 24.dp
private val FrameColor = ItdamPalette.primary400

// High fi 틀 밖 어두운 겹 검정 60%, 안내 글자 #BCBCBC는 맞는 색 역할이 없음
private const val SCRIM_ALPHA = 0.6f
private val ScrimColor = Color.Black.copy(alpha = SCRIM_ALPHA)
private val GuideColor = Color(0xFFBCBCBC)

// High fi에 촬영 버튼 그림 없음, 휴대폰 카메라 앱에서 흔히 쓰는 흰 동그라미
private val ShutterSize = 72.dp
private val ShutterRingWidth = 3.dp
private val BackIconSize = 24.dp

private const val LARGE_FONT_SCALE = 2f
private val PreviewActions = EnvelopeCaptureActions({}, {}, {}, {}, {}, {})

@Composable
private fun EnvelopeCapturePreviewContent(
    step: EnvelopeCaptureStep = EnvelopeCaptureStep.Ready,
    cameraState: CameraState = CameraState.Available,
) {
    ItdamTheme {
        EnvelopeCaptureScreen(step = step, cameraState = cameraState, actions = PreviewActions, cameraPreview = {})
    }
}

@Preview
@Composable
private fun EnvelopeCaptureScreenPreview() {
    EnvelopeCapturePreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun EnvelopeCaptureScreenLargeFontPreview() {
    EnvelopeCapturePreviewContent()
}

@Preview
@Composable
private fun EnvelopeCaptureScreenPermissionPreview() {
    EnvelopeCapturePreviewContent(cameraState = CameraState.PermissionDenied)
}

@Preview
@Composable
private fun EnvelopeCaptureScreenFailedPreview() {
    EnvelopeCapturePreviewContent(step = EnvelopeCaptureStep.Failed(image = null))
}
