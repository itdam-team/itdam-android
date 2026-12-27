package com.itdam.app.domain.rule

import kotlin.test.Test
import kotlin.test.assertEquals

class TextInputRulesTest {
    @Test
    fun withinLimit_isAcceptedAsIs() {
        assertEquals("가나다", limitedInput(previous = "가나", changed = "가나다", maxLength = 3))
        // 꽉 찬 칸에서 지우거나 같은 길이로 바꾸는 것도 그대로 받음
        assertEquals("가다", limitedInput(previous = "가나다", changed = "가다", maxLength = 3))
        assertEquals("가나라", limitedInput(previous = "가나다", changed = "가나라", maxLength = 3))
    }

    @Test
    fun insertingIntoFullText_keepsWrittenText() {
        listOf("새가나다", "가새나다", "가나다새", "가가나다", "가나다다").forEach { changed ->
            assertEquals("가나다", limitedInput(previous = "가나다", changed = changed, maxLength = 3))
        }
    }

    @Test
    fun pasting_acceptsOnlyWhatFits() {
        assertEquals("가12나", limitedInput(previous = "가나", changed = "가1234나", maxLength = 4))
        assertEquals("가나12", limitedInput(previous = "가나", changed = "가나1234", maxLength = 4))
        assertEquals("1234", limitedInput(previous = "", changed = "123456", maxLength = 4))
    }

    @Test
    fun replacingSelection_acceptsOnlyWhatFits() {
        // "나다"를 골라 다섯 글자로 바꿈
        assertEquals("가12라", limitedInput(previous = "가나다라", changed = "가12345라", maxLength = 4))
    }

    @Test
    fun emoji_isNotSplitInHalf() {
        assertEquals("가나다", limitedInput(previous = "가나다", changed = "가나다😀", maxLength = 4))
        assertEquals("가나😀", limitedInput(previous = "가나", changed = "가나😀", maxLength = 4))
        // 앞 반쪽이 같은 이모지를 맨 앞에 넣음
        assertEquals("😀가나", limitedInput(previous = "😀가나", changed = "😁😀가나", maxLength = 4))
    }

    @Test
    fun textAlreadyOverLimit_canOnlyGetShorter() {
        assertEquals("가나다라", limitedInput(previous = "가나다라", changed = "가나다라마", maxLength = 3))
        assertEquals("가나다", limitedInput(previous = "가나다라", changed = "가나다", maxLength = 3))
    }
}
