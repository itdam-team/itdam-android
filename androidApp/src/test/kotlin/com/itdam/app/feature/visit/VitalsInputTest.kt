package com.itdam.app.feature.visit

import kotlin.test.Test
import kotlin.test.assertEquals

class VitalsInputTest {
    @Test
    fun insertingIntoFullValue_keepsWrittenDigits() {
        val vitals = VitalsInput().withSystolic("128").withDiastolic("85").withBloodSugar("1100")

        assertEquals("128", vitals.withSystolic("9128").systolicText)
        assertEquals("1100", vitals.withBloodSugar("19100").bloodSugarText)
        // 숫자가 아닌 글자는 받지 않고, 자리가 남으면 중간에도 들어감
        assertEquals("895", vitals.withDiastolic("8a95").diastolicText)
    }
}
