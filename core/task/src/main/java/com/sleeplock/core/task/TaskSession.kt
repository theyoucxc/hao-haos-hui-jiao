package com.sleeplock.core.task

import kotlin.random.Random

/**
 * 一次封锁拦截中的题目会话：按队列出题，答错累计连错 → 等待时间翻倍（30s→1m→2m…封顶 5m）。
 * 纯逻辑，UI 负责渲染与倒计时 tick。
 */
class TaskSession private constructor(
    private val policy: TaskPolicy,
    private val queue: ArrayDeque<TaskItem>,
) {
    private var done = 0
    private var wrongStreak = 0
    private var waitSeconds = 0

    sealed interface SubmitResult {
        data class Correct(val remaining: Int) : SubmitResult
        data class Wrong(val waitSeconds: Int, val streak: Int) : SubmitResult
    }

    data class Snapshot(
        val current: TaskItem?,
        val total: Int,
        val done: Int,
        val wrongStreak: Int,
        val waitSeconds: Int,
        val completed: Boolean,
    )

    fun current(): TaskItem? = queue.firstOrNull()
    fun isCompleted(): Boolean = queue.isEmpty()

    fun snapshot(): Snapshot = Snapshot(
        current = current(),
        total = done + queue.size,
        done = done,
        wrongStreak = wrongStreak,
        waitSeconds = waitSeconds,
        completed = isCompleted(),
    )

    fun submit(answer: String): SubmitResult {
        if (waitSeconds > 0) return SubmitResult.Wrong(waitSeconds, wrongStreak)
        val cur = queue.firstOrNull()
            ?: return SubmitResult.Correct(queue.size)
        return if (cur.check(answer)) {
            queue.removeFirst()
            done++
            wrongStreak = 0
            waitSeconds = 0
            SubmitResult.Correct(queue.size)
        } else {
            wrongStreak++
            waitSeconds = waitSecondsFor(wrongStreak)
            if (!policy.retrySameOnWrong && queue.size > 1) {
                val head = queue.removeFirst()
                queue.addLast(head)
            }
            SubmitResult.Wrong(waitSeconds, wrongStreak)
        }
    }

    /** UI 每秒调用一次，驱动连错冷却倒计时。 */
    fun tickSecond() {
        if (waitSeconds > 0) waitSeconds--
    }

    private fun waitSecondsFor(streak: Int): Int {
        val base = when (streak) {
            1 -> 30
            2 -> 60
            else -> 120
        }
        return minOf(base * (1 shl (streak - 1)), 300)
    }

    companion object {
        fun build(
            policy: TaskPolicy,
            wordBank: WordBank,
            customPool: List<CustomQuestion>,
            rng: Random = Random.Default,
        ): TaskSession {
            val items = mutableListOf<TaskItem>()
            repeat(policy.mathCount) {
                items += MathItem(MathProblemGenerator.generate(policy.difficulty, rng))
            }
            if (policy.wordCount > 0 && wordBank.size > 0) {
                val words = wordBank.sample(policy.wordCount, rng)
                words.forEach { word ->
                    items += WordItem(word, WordItem.Mode.MEANING_TO_WORD, optionMeanings(word, wordBank, rng))
                }
            }
            val choices = customPool.filterIsInstance<ChoiceQuestion>()
            val fills = customPool.filterIsInstance<FillBlankQuestion>()
            repeat(policy.customCount) {
                when {
                    choices.isNotEmpty() && fills.isNotEmpty() ->
                        if (rng.nextBoolean()) items += ChoiceItem(choices.random(rng)) else items += FillItem(fills.random(rng))
                    choices.isNotEmpty() -> items += ChoiceItem(choices.random(rng))
                    fills.isNotEmpty() -> items += FillItem(fills.random(rng))
                }
            }
            items.shuffle(rng)
            return TaskSession(policy, ArrayDeque(items))
        }

        private fun optionMeanings(target: Word, bank: WordBank, rng: Random): List<String> {
            val others = bank.all()
                .filter { it.word != target.word && it.meaning.isNotBlank() }
                .shuffled(rng).take(3)
            return (others.map { it.meaning } + target.meaning).shuffled(rng)
        }
    }
}