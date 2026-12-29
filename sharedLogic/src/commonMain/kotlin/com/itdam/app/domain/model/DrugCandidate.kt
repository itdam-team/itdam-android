package com.itdam.app.domain.model

/**
 * 04-06 약 이름 검색의 후보 하나, 그 밖의 값(분류 · 효능 등)은 화면에 넣지 않아 담지 않음
 *
 * @param code 식품의약품안전처의 약 번호, 저장하면 서버가 이 번호로 약 사진을 찾음
 * @param imageUrl 약 사진 주소, 없으면 null
 */
public data class DrugCandidate(
    public val code: String,
    public val name: String,
    public val imageUrl: String?,
)
