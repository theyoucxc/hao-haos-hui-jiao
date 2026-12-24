package com.sleeplock.core.media

/**
 * 接力倒计时（纯逻辑，可单测）。每秒调 tick()，恰好走完的那一秒返回 true。
 */
class HandoffTimer(initialSeconds: Int) {
    var remainingSeconds: Int = initialSeconds.coerceAtLeast(0)
        private set

    val finished: Boolean get() = remainingSeconds <= 0

    val running: Boolean get() = remainingSeconds > 0

    /** 推进一秒，返回是否恰好在这一秒走完（封锁触发点）。 */
    fun tick(): Boolean {
        if (remainingSeconds <= 0) return false
        remainingSeconds -= 1
        return remainingSeconds == 0
    }

    fun reset(seconds: Int) {
        remainingSeconds = seconds.coerceAtLeast(0)
    }
}