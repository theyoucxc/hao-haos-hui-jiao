package com.sleeplock.core.enforce

/**
 * 递进规则：连续 2 晚破戒升一档；连续 3 晚达标降一档。可整体关闭（固定档位）。
 * 破戒与达标同时达标时，升档优先（从严）。
 */
object EscalationPolicy {
    const val BREACH_STREAK_TO_UP = 2
    const val SUCCESS_STREAK_TO_DOWN = 3

    fun nextTier(
        current: BlockadeTier,
        consecutiveBreachNights: Int,
        consecutiveSuccessNights: Int,
        escalationEnabled: Boolean = true,
    ): BlockadeTier {
        if (!escalationEnabled) return current
        return when {
            consecutiveBreachNights >= BREACH_STREAK_TO_UP -> current.nextUp() ?: current
            consecutiveSuccessNights >= SUCCESS_STREAK_TO_DOWN -> current.nextDown() ?: current
            else -> current
        }
    }
}