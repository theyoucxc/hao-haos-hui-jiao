package com.sleeplock.core.task

data class TaskPolicy(
    val difficulty: MathDifficulty = MathDifficulty.MEDIUM,
    val mathCount: Int = 1,
    val wordCount: Int = 3,
    val customCount: Int = 0,
    /** true = 答错重来（当前题保留）；false = 答错换题（当前题沉底）。 */
    val retrySameOnWrong: Boolean = false,
) {
    val total: Int get() = mathCount + wordCount + customCount

    companion object {
        /** 档位 1 纯劝退；档位 2/3 任务量递增。 */
        fun forTier(tier: Int): TaskPolicy = when (tier) {
            1 -> TaskPolicy(MathDifficulty.SIMPLE, 0, 0, 0, false)
            2 -> TaskPolicy(MathDifficulty.MEDIUM, 1, 3, 0, true)
            3 -> TaskPolicy(MathDifficulty.HARD, 3, 10, 2, true)
            else -> TaskPolicy()
        }
    }
}