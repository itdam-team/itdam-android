package com.itdam.app.navigation

import com.itdam.app.domain.model.SignupStage
import kotlin.test.Test
import kotlin.test.assertEquals

class StartRoutingTest {
    @Test
    fun notLoggedIn_goesToLogin() {
        assertEquals(LoginRoute, resolveStartRoute(SignupStage.NOT_LOGGED_IN))
    }

    @Test
    fun consentPending_goesToServiceConsent() {
        assertEquals(ServiceConsentRoute, resolveStartRoute(SignupStage.CONSENT_PENDING))
    }

    @Test
    fun basicInfoPending_goesToBasicInfoInput() {
        assertEquals(BasicInfoInputRoute, resolveStartRoute(SignupStage.BASIC_INFO_PENDING))
    }

    @Test
    fun completed_goesToHome() {
        assertEquals(HomeRoute, resolveStartRoute(SignupStage.COMPLETED))
    }
}
