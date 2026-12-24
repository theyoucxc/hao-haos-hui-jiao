package com.sleeplock.core.enforce

/**
 * 一晚封锁会话状态机（纯逻辑，可单测）。
 *
 * IDLE →（设定关闭时间）ARMED →（时间到）ACTIVE
 * ACTIVE →（完成任务）SUCCESS /（紧急出口）BREACH，均进入 BYPASSED
 */
class BlockadeSession(
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
) {
    var state: BlockadeState = BlockadeState.IDLE
        private set

    var closeAtMillis: Long = 0L
        private set

    var tier: BlockadeTier = BlockadeTier.TIER_2
        private set

    /** 本次解锁比关闭时间晚了多少分钟（未到关闭时间恒为 0）。 */
    var lateMinutes: Int = 0
        private set

    var outcome: NightOutcome? = null
        private set

    val settled: Boolean get() = outcome != null

    fun arm(closeAt: Long, tier: BlockadeTier) {
        this.closeAtMillis = closeAt
        this.tier = tier
        this.state = BlockadeState.ARMED
        this.lateMinutes = 0
        this.outcome = null
    }

    /** 到达关闭时间：进入封锁。 */
    fun activate(): Boolean {
        if (state != BlockadeState.ARMED) return false
        state = BlockadeState.ACTIVE
        return true
    }

    /** 用户在封锁期间解锁：记录晚睡分钟数并返回。 */
    fun onUnlockAttempt(): Int {
        if (state != BlockadeState.ACTIVE) return 0
        val late = ((nowMillis() - closeAtMillis) / 60_000L).toInt().coerceAtLeast(0)
        if (late > lateMinutes) lateMinutes = late
        return late
    }

    /** 完成任务解锁：每晚成功。 */
    fun completeSuccess(): Boolean {
        if (!canSettle()) return false
        state = BlockadeState.BYPASSED
        outcome = NightOutcome.SUCCESS
        return true
    }

    /** 使用紧急出口：每晚破戒。 */
    fun bypassWithEmergency(): Boolean {
        if (!canSettle()) return false
        state = BlockadeState.BYPASSED
        outcome = NightOutcome.BREACH
        return true
    }

    private fun canSettle(): Boolean = state == BlockadeState.ACTIVE && outcome == null

    fun reset() {
        state = BlockadeState.IDLE
        closeAtMillis = 0L
        lateMinutes = 0
        outcome = null
    }
}