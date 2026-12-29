package com.itdam.app.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenTransitionsTest {
    @Test
    fun openingAndLeavingScreen_slides() {
        assertEquals(ScreenTransition.SLIDE, screenTransitionOf(from = HomeRoute::class, to = null, isBack = false))
        assertEquals(ScreenTransition.SLIDE, screenTransitionOf(from = null, to = HomeRoute::class, isBack = true))
        assertEquals(ScreenTransition.SLIDE, screenTransitionOf(from = null, to = null, isBack = false))
        assertEquals(ScreenTransition.SLIDE, screenTransitionOf(from = null, to = LoginRoute::class, isBack = true))
    }

    @Test
    fun firstScreen_fades() {
        assertEquals(ScreenTransition.FADE, screenTransitionOf(from = StartRoute::class, to = HomeRoute::class, isBack = false))
        assertEquals(ScreenTransition.FADE, screenTransitionOf(from = StartRoute::class, to = null, isBack = false))
    }

    @Test
    fun screenOpenedAfterClearingStack_fades() {
        // 로그인이나 가입을 마친 뒤의 홈, 로그아웃과 탈퇴 뒤의 로그인
        assertEquals(ScreenTransition.FADE, screenTransitionOf(from = LoginRoute::class, to = HomeRoute::class, isBack = false))
        assertEquals(ScreenTransition.FADE, screenTransitionOf(from = null, to = HomeRoute::class, isBack = false))
        assertEquals(ScreenTransition.FADE, screenTransitionOf(from = null, to = LoginRoute::class, isBack = false))
    }

    @Test
    fun medicationTabs_fadeOnlyBetweenEachOther() {
        val record = MedicationRecordRoute::class
        val list = MedicationListRoute::class
        assertEquals(ScreenTransition.FADE, screenTransitionOf(from = record, to = list, isBack = false))
        assertEquals(ScreenTransition.FADE, screenTransitionOf(from = list, to = record, isBack = false))
        assertEquals(ScreenTransition.SLIDE, screenTransitionOf(from = HomeRoute::class, to = record, isBack = false))
        assertEquals(ScreenTransition.SLIDE, screenTransitionOf(from = list, to = HomeRoute::class, isBack = true))
    }
}
