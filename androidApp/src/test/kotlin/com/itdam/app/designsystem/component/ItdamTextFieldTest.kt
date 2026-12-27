package com.itdam.app.designsystem.component

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ItdamTextFieldTest {
    @Test
    fun acceptedText_keepsValueAsTyped() {
        val typed = TextFieldValue(text = "가나", selection = TextRange(1), composition = TextRange(0, 1))

        assertSame(typed, typed.withAcceptedText("가나"))
    }

    @Test
    fun rejectedText_putsCursorBackWhereItWas() {
        // 맨 앞, 중간, 맨 끝에 넣은 글자를 받지 않음
        assertEquals(cursorAt("가나다", 0), cursorAt("새가나다", 1).withAcceptedText("가나다"))
        assertEquals(cursorAt("가나다", 1), cursorAt("가새글나다", 3).withAcceptedText("가나다"))
        assertEquals(cursorAt("가나다", 3), cursorAt("가나다새", 4).withAcceptedText("가나다"))
    }

    @Test
    fun partlyAcceptedText_putsCursorAfterAcceptedPart() {
        assertEquals(cursorAt("가12나", 3), cursorAt("가1234나", 5).withAcceptedText("가12나"))
    }

    @Test
    fun textChangedOutside_keepsCursorInRange() {
        assertEquals(cursorAt("", 0), cursorAt("가나다", 1).withAcceptedText(""))
        assertEquals(cursorAt("스텐트", 3), cursorAt("", 0).withAcceptedText("스텐트"))
    }

    private fun cursorAt(
        text: String,
        index: Int,
    ) = TextFieldValue(text = text, selection = TextRange(index))
}
