package com.itdam.app.domain.rule

/**
 * 글자 수 제한이 있는 칸의 새 값, 넘치면 새로 넣은 글자 가운데 들어갈 만큼만 받음
 * 뒤에서부터 자르면 칸의 중간에 넣을 때 이미 적어 둔 맨 끝 글자가 지워짐
 *
 * @param previous 고치기 전 값
 * @param changed 고친 뒤 값
 */
public fun limitedInput(
    previous: String,
    changed: String,
    maxLength: Int,
): String {
    if (changed.length <= maxLength) return changed
    val keptStart = previous.commonPrefixWith(changed)
    val keptEnd = previous.drop(keptStart.length).commonSuffixWith(changed.drop(keptStart.length))
    val inserted = changed.substring(keptStart.length, changed.length - keptEnd.length)
    val room = (maxLength - keptStart.length - keptEnd.length).coerceAtLeast(0)
    return keptStart + inserted.take(room).dropBrokenEnd() + keptEnd
}

/** 이모지처럼 두 칸을 쓰는 글자가 반쪽만 남지 않게 함 */
private fun String.dropBrokenEnd(): String = if (lastOrNull()?.isHighSurrogate() == true) dropLast(1) else this
