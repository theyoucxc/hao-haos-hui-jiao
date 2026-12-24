package com.sleeplock.core.enforce

import java.time.LocalDate

/**
 * 每晚紧急出口使用次数账本，跨天自动清零。
 */
class EmergencyLedger(
    private val nowDate: () -> LocalDate = { LocalDate.now() },
) {
    private var currentKey: String = nowDate().toString()
    private var usedToday: Int = 0

    fun remaining(policy: EmergencyPolicy): Int {
        rolloverIfNeeded()
        return (policy.dailyLimit - usedToday).coerceAtLeast(0)
    }

    fun canUse(policy: EmergencyPolicy): Boolean {
        rolloverIfNeeded()
        return usedToday < policy.dailyLimit
    }

    /** 记录一次使用。超限时不记账并返回 false。 */
    fun recordUse(policy: EmergencyPolicy): Boolean {
        rolloverIfNeeded()
        if (usedToday >= policy.dailyLimit) return false
        usedToday += 1
        return true
    }

    private fun rolloverIfNeeded() {
        val today = nowDate().toString()
        if (today != currentKey) {
            currentKey = today
            usedToday = 0
        }
    }

    fun snapshot(): Pair<String, Int> = currentKey to usedToday
}