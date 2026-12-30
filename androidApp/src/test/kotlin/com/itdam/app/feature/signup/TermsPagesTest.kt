package com.itdam.app.feature.signup

import com.itdam.app.domain.model.ConsentDocumentType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class TermsPagesTest {
    @Test
    fun privacyPolicy_hasPage() {
        assertNotNull(ConsentDocumentType.PRIVACY_POLICY.pageUrl)
    }

    @Test
    fun pageUrls_areHttpsAndDifferentForEachDocument() {
        val urls = ConsentDocumentType.entries.mapNotNull { it.pageUrl }

        assertEquals(urls, urls.filter { it.startsWith("https://") })
        assertEquals(urls.size, urls.toSet().size)
    }
}
