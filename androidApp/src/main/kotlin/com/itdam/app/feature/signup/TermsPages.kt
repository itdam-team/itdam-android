package com.itdam.app.feature.signup

import com.itdam.app.domain.model.ConsentDocumentType

/** 약관 · 방침 전문을 둔 노션 공개 페이지 주소, 페이지가 아직 없으면 null */
internal val ConsentDocumentType.pageUrl: String?
    get() =
        when (this) {
            ConsentDocumentType.TERMS_OF_SERVICE -> TERMS_OF_SERVICE_URL
            ConsentDocumentType.PRIVACY_POLICY -> PRIVACY_POLICY_URL
            ConsentDocumentType.HEALTH_INFORMATION -> HEALTH_INFORMATION_URL
        }

// 처리방침만 다른 워크스페이스에 있어 도메인이 다름
private const val TERMS_OF_SERVICE_URL = "https://grizzled-bone-c96.notion.site/446a5ed4dedf8066a107df0477df07c8"
private const val PRIVACY_POLICY_URL = "https://adventurous-opera-c59.notion.site/43fb2d702ea0804abf5edd41ec4cd096"
private const val HEALTH_INFORMATION_URL = "https://grizzled-bone-c96.notion.site/446a5ed4dedf81d7ba8ff82b14843d6b"
