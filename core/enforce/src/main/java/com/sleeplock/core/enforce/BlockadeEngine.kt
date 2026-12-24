package com.sleeplock.core.enforce

import java.time.LocalDate

/**
 * 封锁引擎：把档位递进、会话状态机、紧急账本串起来。
 * app 模块在关键时机调用即可；连续天数等跨夜数据由 app 持久化后回填。
 */
class BlockadeEngine(
    private val session: BlockadeSession = BlockadeSession(),
    private val ledger: EmergencyLedger = EmergencyLedger(),
    private val nowDate: () -> LocalDate = { LocalDate.now() },
) {
    private var consecutiveBreachNights: Int = 0
    private var consecutiveSuccessNights: Int = 0
    private var escalationEnabled: Boolean = true

    val blockadeSession: BlockadeSession get() = session

    /** 每夜开始：按当前连续记录递进后的档位设防。 */
    fun startNight(closeAtMillis: Long, baseTier: BlockadeTier) {
        session.arm(closeAtMillis, escalate(baseTier))
    }

    fun onCloseTimeReached() {
        session.activate()
    }

    fun onUnlockAttempt(): Int = session.onUnlockAttempt()

    fun onTasksCompleted() {
        if (!session.completeSuccess()) return
        consecutiveSuccessNights += 1
        consecutiveBreachNights = 0
    }

    fun onEmergencyUsed(policy: EmergencyPolicy): Boolean {
        if (!ledger.recordUse(policy)) return false
        if (!session.bypassWithEmergency()) return false
        consecutiveBreachNights += 1
        consecutiveSuccessNights = 0
        return true
    }

    fun canUseEmergency(policy: EmergencyPolicy): Boolean = ledger.canUse(policy)

    fun remainingEmergency(policy: EmergencyPolicy): Int = ledger.remaining(policy)

    fun setStreaks(breach: Int, success: Int) {
        consecutiveBreachNights = breach.coerceAtLeast(0)
        consecutiveSuccessNights = success.coerceAtLeast(0)
    }

    fun streaks(): Pair<Int, Int> = consecutiveBreachNights to consecutiveSuccessNights

    fun setEscalationEnabled(enabled: Boolean) {
        escalationEnabled = enabled
    }

    fun isEscalationEnabled(): Boolean = escalationEnabled

    private fun escalate(base: BlockadeTier): BlockadeTier =
        EscalationPolicy.nextTier(base, consecutiveBreachNights, consecutiveSuccessNights, escalationEnabled)
}