package com.itdam.app.feature.medication

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/** [isIgnoring]이 참일 때 시작한 손가락 누르기와 끌기를 안쪽 내용에 전하지 않음, 화면 읽기의 누르기는 그대로 받음 */
internal fun Modifier.ignoreTouches(isIgnoring: () -> Boolean): Modifier =
    pointerInput(isIgnoring) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!isIgnoring()) return@awaitEachGesture
            down.consume()
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
