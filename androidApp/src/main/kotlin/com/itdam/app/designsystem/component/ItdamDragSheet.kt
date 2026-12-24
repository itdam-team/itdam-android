package com.itdam.app.designsystem.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * [ItdamDragSheet]의 위치, 화면 아래에서 시트가 보이는 높이로 나타냄
 * 접혀 있을 때도 [collapsedHeight]만큼 보이는 것으로 보고, 그 자리의 바에서 시작한 끌기를 [dragBy]로 넘겨받음
 * 완전히 접히면 [onCollapsed] 호출
 */
@Stable
internal class DragSheetState(
    private val scope: CoroutineScope,
    private val flingVelocity: Float,
    startsExpanded: Boolean,
    private val onCollapsed: () -> Unit,
) {
    /** 완전히 펼쳐져 멈춘 상태, 끌거나 움직이는 동안은 거짓 */
    var isExpanded by mutableStateOf(startsExpanded)
        private set

    /** 접히는 중이라 곧 사라질 상태, 이때는 어두운 바깥이 뒤 화면의 누름을 막지 않음 */
    var isCollapsing by mutableStateOf(false)
        private set

    /** 접혔을 때 그 자리에 보이는 바의 높이 */
    var collapsedHeight by mutableFloatStateOf(0f)

    private var expandedHeight by mutableFloatStateOf(0f)
    private var position by mutableFloatStateOf(0f)

    private var movement: Job? = null
    private var isMovingUp = false
    private var upwardVelocity = 0f

    /** 화면 아래에서 시트 위 끝까지의 높이, 펼친 동안에는 내용의 높이가 바뀌면 바로 따라감 */
    val visibleHeight: Float
        get() =
            when {
                isExpanded -> expandedHeight
                expandedHeight == 0f -> position.coerceAtLeast(collapsedHeight)
                else -> position.coerceIn(collapsedHeight, expandedHeight.coerceAtLeast(collapsedHeight))
            }

    /** 접힘 0, 펼침 1 */
    val progress: Float
        get() {
            val distance = expandedHeight - collapsedHeight
            return if (distance > 0f) ((visibleHeight - collapsedHeight) / distance).coerceIn(0f, 1f) else 0f
        }

    /** 손가락이 움직인 만큼 옮기고 실제로 옮긴 거리를 돌려줌, [delta]는 아래쪽이 양수 */
    fun dragBy(delta: Float): Float {
        val before = visibleHeight
        // 끌기를 막 시작해 시트의 높이를 아직 모르면 손가락을 그대로 따라감
        val limit = if (expandedHeight == 0f) Float.MAX_VALUE else expandedHeight.coerceAtLeast(collapsedHeight)
        val after = (before - delta).coerceIn(collapsedHeight, limit)
        if (after == before) return 0f
        stopMoving()
        position = after
        isExpanded = false
        return before - after
    }

    /** 손을 뗐을 때 [settlesExpanded]에 따라 펼치거나 접음, [velocity]는 아래쪽이 양수 */
    suspend fun settle(velocity: Float) {
        if (isExpanded) return
        moveTo(expands = settlesExpanded(progress, upwardVelocity = -velocity, flingVelocity), initialVelocity = -velocity)
        movement?.join()
    }

    /** 한 번에 펼침 */
    fun expand() {
        if (!isExpanded) moveTo(expands = true)
    }

    /** 한 번에 접음 */
    fun collapse() = moveTo(expands = false)

    /** 움직임 없이 바로 접힌 자리로 돌림, [onCollapsed]는 부르지 않음 */
    fun snapToCollapsed() {
        stopMoving()
        position = collapsedHeight
        isExpanded = false
    }

    /** 시트를 잰 높이, 펼치는 도중에 바뀌면 새 높이까지 이어서 움직임 */
    fun updateExpandedHeight(height: Float) {
        if (height == expandedHeight) return
        expandedHeight = height
        if (isMovingUp) moveTo(expands = true, initialVelocity = upwardVelocity)
    }

    private fun moveTo(
        expands: Boolean,
        initialVelocity: Float = 0f,
    ) {
        val start = visibleHeight
        stopMoving()
        position = start
        isExpanded = false
        isMovingUp = expands
        isCollapsing = !expands
        upwardVelocity = initialVelocity
        // 처음 펼칠 때는 시트의 높이를 잰 뒤 updateExpandedHeight에서 시작
        if (expands && expandedHeight == 0f) return
        movement =
            scope.launch {
                animate(
                    initialValue = start,
                    targetValue = if (expands) expandedHeight else collapsedHeight,
                    initialVelocity = initialVelocity,
                    animationSpec = MoveSpec,
                ) { value, velocity ->
                    position = value
                    upwardVelocity = velocity
                }
                isMovingUp = false
                isCollapsing = false
                if (expands) isExpanded = true else onCollapsed()
            }
    }

    private fun stopMoving() {
        movement?.cancel()
        movement = null
        isMovingUp = false
        isCollapsing = false
    }
}

/** 빠르게 밀었으면 민 쪽으로, 아니면 절반을 넘겼을 때만 펼침 */
internal fun settlesExpanded(
    progress: Float,
    upwardVelocity: Float,
    flingVelocity: Float,
): Boolean =
    when {
        upwardVelocity >= flingVelocity -> true
        upwardVelocity <= -flingVelocity -> false
        else -> progress > EXPAND_THRESHOLD
    }

/** [startsExpanded]면 움직임 없이 펼친 모습으로 시작 */
@Composable
internal fun rememberDragSheetState(
    startsExpanded: Boolean,
    onCollapsed: () -> Unit,
): DragSheetState {
    val scope = rememberCoroutineScope()
    val currentOnCollapsed by rememberUpdatedState(onCollapsed)
    val flingVelocity = with(LocalDensity.current) { FlingVelocity.toPx() }
    return remember(scope) {
        DragSheetState(scope, flingVelocity, startsExpanded, onCollapsed = { currentOnCollapsed() })
    }
}

/**
 * 화면 안에 직접 그려 손가락을 따라 움직이는 시트, 별도 창이 아니라 다른 부품에서 시작한 끌기를 이어받을 수 있음
 * 시트를 끌거나 어두운 바깥을 눌러 닫고, 안쪽 내용이 맨 위일 때 끌어내리면 스크롤 대신 시트가 내려감
 * 뒤 화면은 올라온 만큼 어두워짐, 화면 읽기에서 뒤 화면을 빼는 것과 뒤로 가기는 쓰는 화면에서 처리
 */
@Composable
internal fun ItdamDragSheet(
    state: DragSheetState,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val connection = remember(state) { DragSheetScrollConnection(state) }
    Box(modifier = modifier.fillMaxSize()) {
        Spacer(
            modifier =
                Modifier
                    .matchParentSize()
                    .drawBehind { drawRect(ScrimColor, alpha = state.progress) }
                    .then(if (state.isCollapsing) Modifier else Modifier.pointerInput(state) { detectTapGestures { state.collapse() } }),
        )
        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .placeByVisibleHeight(state)
                    .clip(RoundedCornerShape(topStart = ItdamTheme.radius.xxl, topEnd = ItdamTheme.radius.xxl))
                    .semantics {
                        paneTitle = title
                        isTraversalGroup = true
                    }.trackTouch(connection)
                    .nestedScroll(connection)
                    .draggable(
                        state = rememberDraggableState { state.dragBy(it) },
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity -> state.settle(velocity) },
                    ),
        ) {
            content()
        }
    }
}

/** 시트의 높이를 재어 넘기고, 보이는 높이만큼만 화면 아래에서 올라오게 둠 */
private fun Modifier.placeByVisibleHeight(state: DragSheetState): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minHeight = 0))
        state.updateExpandedHeight(placeable.height.toFloat())
        layout(placeable.width, placeable.height) {
            placeable.place(x = 0, y = (placeable.height - state.visibleHeight).roundToInt())
        }
    }

/** 시트 안의 스크롤이 손가락으로 끈 것인지 [connection]에 알림, 휠도 끌기와 같은 종류의 스크롤로 전달되어 따로 가려냄 */
private fun Modifier.trackTouch(connection: DragSheetScrollConnection): Modifier =
    pointerInput(connection) {
        awaitPointerEventScope {
            while (true) {
                when (awaitPointerEvent(PointerEventPass.Initial).type) {
                    PointerEventType.Press -> connection.isTouchScroll = true
                    PointerEventType.Scroll -> connection.isTouchScroll = false
                }
            }
        }
    }

/**
 * 시트 안의 스크롤과 시트 끌기를 나눔, 시트가 다 펼쳐지기 전에는 시트가 먼저 움직임
 * 휠과 화면 읽기의 스크롤은 손을 떼는 때가 없어 시트가 중간에 멈추므로 [isTouchScroll]일 때만 시트를 움직임
 */
internal class DragSheetScrollConnection(
    private val state: DragSheetState,
) : NestedScrollConnection {
    /** 손가락을 대고 끄는 스크롤인지, 손을 떼면 거짓 */
    var isTouchScroll = false

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset = if (movesSheet(source) && !state.isExpanded) Offset(x = 0f, y = state.dragBy(available.y)) else Offset.Zero

    // 안쪽 내용이 맨 위에 닿고 남은 거리만큼 시트가 내려감
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = if (movesSheet(source) && available.y > 0f) Offset(x = 0f, y = state.dragBy(available.y)) else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity {
        isTouchScroll = false
        if (state.isExpanded) return Velocity.Zero
        state.settle(available.y)
        return available
    }

    private fun movesSheet(source: NestedScrollSource): Boolean = isTouchScroll && source == NestedScrollSource.UserInput
}

/** 손을 뗐을 때 펼치는 기준, 접힌 자리와 펼친 자리의 절반 */
private const val EXPAND_THRESHOLD = 0.5f

/** 빠르게 민 것으로 보는 초당 거리, Material 바텀시트와 같은 값 */
private val FlingVelocity = 125.dp

/** 움직임이 끝난 것으로 보는 남은 거리(px), 정하지 않으면 눈에 보이지 않는 거리까지 움직여 늦게 끝남 */
private const val MOVE_END_DISTANCE = 1f

/** 놓은 뒤 움직이는 모양, 끝에서 튀지 않음 */
private val MoveSpec =
    spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = MOVE_END_DISTANCE,
    )

private const val PREVIEW_TITLE = "시트"
private const val PREVIEW_TEXT = "시트 내용"
private const val LARGE_FONT_SCALE = 2f

@Composable
private fun PreviewDragSheet() {
    ItdamTheme {
        ItdamDragSheet(state = rememberDragSheetState(startsExpanded = true, onCollapsed = {}), title = PREVIEW_TITLE) {
            Text(
                text = PREVIEW_TEXT,
                style = ItdamTheme.typography.medium16,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(ItdamTheme.colors.bgSurface)
                        .padding(ItdamTheme.spacing.xl),
            )
        }
    }
}

@Preview
@Composable
private fun ItdamDragSheetPreview() {
    PreviewDragSheet()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun ItdamDragSheetLargeFontPreview() {
    PreviewDragSheet()
}
