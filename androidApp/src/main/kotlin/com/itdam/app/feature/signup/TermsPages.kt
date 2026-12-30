package com.itdam.app.feature.signup

import com.itdam.app.domain.model.ConsentDocumentType

/** 약관 · 방침 전문을 둔 노션 공개 페이지 주소, 페이지가 아직 없으면 null */
internal val ConsentDocumentType.pageUrl: String?
    get() =
        when (this) {
            // 임시 - 서비스 이용약관 페이지 나오면 교체
            ConsentDocumentType.TERMS_OF_SERVICE -> null

            ConsentDocumentType.PRIVACY_POLICY -> PRIVACY_POLICY_URL

            // 임시 - 건강정보 수집·이용방침 페이지 나오면 교체
            ConsentDocumentType.HEALTH_INFORMATION -> null
        }

private const val PRIVACY_POLICY_URL = "https://adventurous-opera-c59.notion.site/43fb2d702ea0804abf5edd41ec4cd096"
