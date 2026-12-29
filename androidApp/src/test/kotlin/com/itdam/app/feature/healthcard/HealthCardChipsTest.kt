package com.itdam.app.feature.healthcard

import kotlin.test.Test
import kotlin.test.assertEquals

class HealthCardChipsTest {
    @Test
    fun arrange_fitsInOneLine_hasNoToggle() {
        // 40 + 10 + 50 = 100으로 폭에 딱 맞음
        assertEquals(ChipArrangement(listOf(listOf(0, 1)), TogglePlace.NONE), arrange(40, 50))
        assertEquals(ChipArrangement(listOf(listOf(0, 1)), TogglePlace.NONE), arrange(40, 50, expanded = true))
    }

    @Test
    fun arrange_empty_hasNoLine() {
        assertEquals(ChipArrangement(emptyList(), TogglePlace.NONE), arrange())
    }

    @Test
    fun arrangeCollapsed_overflow_keepsOneLineWithToggle() {
        // 30 + 10 + 30 + 10 + 20 = 100으로 버튼까지 딱 맞음
        assertEquals(ChipArrangement(listOf(listOf(0, 1)), TogglePlace.LAST_LINE), arrange(30, 30, 30))
    }

    @Test
    fun arrangeCollapsed_noRoomForToggle_dropsLastChip() {
        // 첫 줄에 칩 두 개가 들어가지만 버튼까지 놓으면 101이라 하나를 감춤
        assertEquals(ChipArrangement(listOf(listOf(0)), TogglePlace.LAST_LINE), arrange(30, 31, 30))
    }

    @Test
    fun arrangeCollapsed_longFirstChip_putsToggleOnNewLine() {
        assertEquals(ChipArrangement(listOf(listOf(0)), TogglePlace.NEW_LINE), arrange(100, 30))
    }

    @Test
    fun arrangeExpanded_showsAllChips_withToggleAfterLastChip() {
        assertEquals(
            ChipArrangement(listOf(listOf(0, 1), listOf(2)), TogglePlace.LAST_LINE),
            arrange(40, 50, 70, expanded = true),
        )
    }

    @Test
    fun arrangeExpanded_noRoomInLastLine_putsToggleOnNewLine() {
        assertEquals(
            ChipArrangement(listOf(listOf(0, 1), listOf(2)), TogglePlace.NEW_LINE),
            arrange(40, 50, 71, expanded = true),
        )
    }

    @Test
    fun arrange_withoutToggle_showsAllChips() {
        assertEquals(
            ChipArrangement(listOf(listOf(0, 1), listOf(2)), TogglePlace.NONE),
            arrange(40, 50, 70, toggleWidth = null),
        )
    }

    private fun arrange(
        vararg chipWidths: Int,
        toggleWidth: Int? = TOGGLE_WIDTH,
        expanded: Boolean = false,
    ): ChipArrangement =
        arrangeChips(
            chipWidths = chipWidths.toList(),
            toggleWidth = toggleWidth,
            gap = GAP,
            maxWidth = MAX_WIDTH,
            expanded = expanded,
        )

    private companion object {
        const val MAX_WIDTH = 100
        const val GAP = 10
        const val TOGGLE_WIDTH = 20
    }
}
