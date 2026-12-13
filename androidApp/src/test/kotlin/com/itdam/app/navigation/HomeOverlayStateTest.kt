package com.itdam.app.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeOverlayStateTest {

    private val closed = HomeOverlayState()
    private val addMenuOpen = HomeOverlayState(isAddMenuOpen = true)
    private val sheetExpanded = HomeOverlayState(isHealthCardExpanded = true)
    private val popupOnSheet = HomeOverlayState(isHealthCardExpanded = true, isPopupOnSheetOpen = true)
    private val leftFromSheet = HomeOverlayState(expandsHealthCardOnReturn = true)

    @Test
    fun startsAllClosed() {
        assertFalse(closed.isAddMenuOpen)
        assertFalse(closed.isHealthCardExpanded)
        assertFalse(closed.isPopupOnSheetOpen)
        assertFalse(closed.handlesBack)
    }

    @Test
    fun addButton_hiddenWhileSheetExpanded() {
        assertTrue(closed.isAddButtonVisible)
        assertFalse(sheetExpanded.isAddButtonVisible)
    }

    @Test
    fun openAddMenu_whenSheetCollapsed_opensMenu() {
        assertEquals(addMenuOpen, closed.openAddMenu())
    }

    @Test
    fun openAddMenu_whenSheetExpanded_staysSame() {
        assertEquals(sheetExpanded, sheetExpanded.openAddMenu())
    }

    @Test
    fun expandHealthCard_whenCollapsed_expandsSheet() {
        assertEquals(sheetExpanded, closed.expandHealthCard())
    }

    @Test
    fun expandHealthCard_whenAddMenuOpen_staysSame() {
        assertEquals(addMenuOpen, addMenuOpen.expandHealthCard())
    }

    @Test
    fun openPopupOnSheet_whenSheetExpanded_opensPopup() {
        assertEquals(popupOnSheet, sheetExpanded.openPopupOnSheet())
    }

    @Test
    fun openPopupOnSheet_whenSheetCollapsed_staysSame() {
        assertEquals(closed, closed.openPopupOnSheet())
    }

    @Test
    fun closePopupOnSheet_keepsSheetExpanded() {
        assertEquals(sheetExpanded, popupOnSheet.closePopupOnSheet())
    }

    @Test
    fun collapseHealthCard_closesPopupToo() {
        assertEquals(closed, popupOnSheet.collapseHealthCard())
    }

    @Test
    fun back_closesAddMenuFirst() {
        assertEquals(closed, addMenuOpen.back())
    }

    @Test
    fun back_closesPopupBeforeSheet() {
        assertEquals(sheetExpanded, popupOnSheet.back())
    }

    @Test
    fun back_collapsesSheetLast() {
        assertEquals(closed, sheetExpanded.back())
    }

    @Test
    fun back_whenAllClosed_isNotHandled() {
        assertFalse(closed.handlesBack)
        assertEquals(closed, closed.back())
    }

    @Test
    fun handlesBack_whileAnythingOpen() {
        assertTrue(addMenuOpen.handlesBack)
        assertTrue(sheetExpanded.handlesBack)
        assertTrue(popupOnSheet.handlesBack)
    }

    @Test
    fun arriveFromOtherScreen_closesEverything() {
        assertEquals(closed, popupOnSheet.arriveFromOtherScreen())
    }

    @Test
    fun leaveFromHealthCard_hidesSheetAndPopup_andRemembersToExpand() {
        assertEquals(leftFromSheet, sheetExpanded.leaveFromHealthCard())
        assertEquals(leftFromSheet, popupOnSheet.leaveFromHealthCard())
    }

    @Test
    fun leaveFromHealthCard_whenSheetCollapsed_staysSame() {
        assertEquals(closed, closed.leaveFromHealthCard())
    }

    @Test
    fun returnFromOtherScreen_afterLeavingSheet_expandsSheet() {
        assertEquals(sheetExpanded, leftFromSheet.returnFromOtherScreen())
    }

    @Test
    fun returnFromOtherScreen_withoutLeavingSheet_staysSame() {
        assertEquals(closed, closed.returnFromOtherScreen())
    }

    @Test
    fun arriveFromOtherScreen_afterLeavingSheet_forgetsToExpand() {
        assertEquals(closed, leftFromSheet.arriveFromOtherScreen())
        assertFalse(leftFromSheet.handlesBack)
    }
}
