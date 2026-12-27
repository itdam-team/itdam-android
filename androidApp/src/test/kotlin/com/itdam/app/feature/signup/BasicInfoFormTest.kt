package com.itdam.app.feature.signup

import kotlin.test.Test
import kotlin.test.assertEquals

class BasicInfoFormTest {
    @Test
    fun name_isCutAtTwentyCharacters() {
        val longestName = "가".repeat(20)

        assertEquals(longestName, BasicInfoForm().withName(longestName).name)
        assertEquals(longestName, BasicInfoForm().withName(longestName + "나").name)
    }
}
