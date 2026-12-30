package com.itdam.app.feature.medication

/**
 * 같은 내용을 겹쳐 조회할 때의 순서
 * 먼저 시작한 조회가 늦게 끝나도 나중에 시작한 조회의 결과가 남게 함, 조회를 멈추지 않아 저장 뒤의 조회를 기다릴 수 있음
 */
internal class LoadOrder {
    private var lastStarted = 0
    private var lastApplied = 0

    /** 조회를 시작할 때 받는 순서 */
    fun start(): Int = ++lastStarted

    /** 성공한 결과를 반영해도 되는지, 나중에 시작한 조회가 이미 반영됐으면 false */
    fun tryApply(order: Int): Boolean {
        if (order < lastApplied) return false
        lastApplied = order
        return true
    }

    /** 가장 나중에 시작한 조회인지, 실패 표시는 이 조회만 바꿈 */
    fun isLatest(order: Int): Boolean = order == lastStarted
}
