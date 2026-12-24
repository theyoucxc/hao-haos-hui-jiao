package com.sleeplock.core.task

enum class TaskKind { MATH, WORD, CUSTOM_CHOICE, CUSTOM_FILL }

sealed interface TaskItem {
    val kind: TaskKind
    val prompt: String
    val inputHint: String
    val correctAnswer: String?
    fun check(raw: String): Boolean
}

data class MathItem(val problem: MathProblem) : TaskItem {
    override val kind get() = TaskKind.MATH
    override val prompt get() = problem.prompt
    override val inputHint get() = "输入答案"
    override val correctAnswer get() = problem.answer
    override fun check(raw: String) = MathAnswerMatcher.matches(raw, problem.answer)
}

data class WordItem(
    val word: Word,
    val mode: Mode = Mode.MEANING_TO_WORD,
    /** 非空时渲染成 A/B/C/D 选择按钮，空时渲染成输入框。 */
    val options: List<String> = emptyList(),
) : TaskItem {
    enum class Mode { MEANING_TO_WORD, WORD_TO_MEANING }
    override val kind get() = TaskKind.WORD
    override val prompt get() = if (mode == Mode.MEANING_TO_WORD)
        "请写出「${word.meaning}」对应的英文单词"
    else
        "请选择「${word.word}」的正确释义"
    override val inputHint get() = if (mode == Mode.MEANING_TO_WORD) "输入英文单词" else "选择 A/B/C/D"
    override val correctAnswer get() = "${word.word}（${word.meaning}）"
    override fun check(raw: String): Boolean = when (mode) {
        Mode.MEANING_TO_WORD -> fuzzyMatch(raw, word.word)
        Mode.WORD_TO_MEANING -> {
            val idx = parseOptionIndex(raw) ?: return false
            options.getOrNull(idx) == word.meaning
        }
    }
}

data class ChoiceItem(val question: ChoiceQuestion) : TaskItem {
    override val kind get() = TaskKind.CUSTOM_CHOICE
    override val prompt get() = question.prompt
    override val inputHint get() = "选择 A/B/C/D"
    override val correctAnswer get() = question.options.getOrNull(question.answerIndex)
    override fun check(raw: String) = question.check(raw)
}

data class FillItem(val question: FillBlankQuestion) : TaskItem {
    override val kind get() = TaskKind.CUSTOM_FILL
    override val prompt get() = question.prompt
    override val inputHint get() = "输入答案"
    override val correctAnswer get() = question.answer
    override fun check(raw: String) = question.check(raw)
}