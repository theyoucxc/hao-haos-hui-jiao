package com.sleeplock.core.enforce

import com.sleeplock.core.task.TaskPolicy

/**
 * 防御档位：决定拦截页任务强度。
 * TIER_1 纯劝退（0 题）；TIER_2 标准（1 数学 + 3 单词）；TIER_3 严格（3 数学 + 10 单词 + 2 自定义）。
 */
enum class BlockadeTier(val level: Int) {
    TIER_1(1),
    TIER_2(2),
    TIER_3(3);

    fun taskPolicy(): TaskPolicy = TaskPolicy.forTier(level)

    fun nextUp(): BlockadeTier? = if (this == TIER_3) null else values()[ordinal + 1]

    fun nextDown(): BlockadeTier? = if (this == TIER_1) null else values()[ordinal - 1]

    companion object {
        fun byLevel(level: Int): BlockadeTier =
            values().firstOrNull { it.level == level } ?: TIER_2
    }
}