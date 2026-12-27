package com.itdam.app.data.fake

/** 탈퇴하거나 서버 계정으로 로그인하면 처음 상태로 돌아가는 mock 데이터 */
internal interface ResettableFakeData {
    /** 사용자가 바꾼 내용을 지우고 처음 가상 데이터로 되돌림 */
    fun reset()
}
