package com.itdam.app.feature.signup

import com.itdam.app.domain.model.ConsentDocumentType
import kotlin.test.Test
import kotlin.test.assertEquals

class TermsPagesTest {
    @Test
    fun pageUrls_areHttpsAndDifferentForEachDocument() {
        val urls = ConsentDocumentType.entries.map { it.pageUrl }

        assertEquals(urls, urls.filter { it.startsWith("https://") })
        assertEquals(urls.size, urls.toSet().size)
    }
}
