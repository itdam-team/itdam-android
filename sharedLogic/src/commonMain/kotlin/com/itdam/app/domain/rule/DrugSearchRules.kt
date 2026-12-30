package com.itdam.app.domain.rule

/** 04-06 약 이름 검색의 한도, 서버가 받는 값과 같음 */
public object DrugSearchLimits {
    /** 검색을 시작하는 글자 수 */
    public const val QUERY_MIN_LENGTH: Int = 2

    /** 검색어의 최대 글자 수 */
    public const val QUERY_MAX_LENGTH: Int = 50

    /** 한 번에 받는 후보 수 */
    public const val MAX_CANDIDATES: Int = 20
}

/** 적은 약 이름으로 만든 검색어, 검색하기에 짧으면 null */
public fun drugSearchQuery(name: String): String? =
    name
        .trim()
        .take(DrugSearchLimits.QUERY_MAX_LENGTH)
        .trim()
        .takeIf { it.length >= DrugSearchLimits.QUERY_MIN_LENGTH }
