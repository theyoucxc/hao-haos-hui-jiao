package com.sleeplock.core.task

/** 用户自定义题目：进“自定义池”，与内置题目并行抽取。难度标签可选。 */
sealed interface CustomQuestion {
    val prompt: String
    val difficultyTag: String?
    fun check(raw: String): Boolean
}

data class ChoiceQuestion(
    override val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    override val difficultyTag: String? = null,
) : CustomQuestion {
    init { require(options.size >= 2 && answerIndex in options.indices) }
    override fun check(raw: String): Boolean {
        val idx = parseOptionIndex(raw) ?: return false
        return idx == answerIndex
    }
}

data class FillBlankQuestion(
    override val prompt: String,
    val answer: String,
    /** true = 忽略大小写/空格/下划线/连字符比较 */
    val fuzzy: Boolean = true,
    override val difficultyTag: String? = null,
) : CustomQuestion {
    override fun check(raw: String): Boolean =
        if (fuzzy) fuzzyMatch(raw, answer) else raw.trim() == answer.trim()
}

fun parseOptionIndex(raw: String): Int? {
    val t = raw.trim().uppercase()
    if (t.length == 1 && t[0] in 'A'..'Z') return t[0] - 'A'
    return t.toIntOrNull()?.minus(1)?.takeIf { it >= 0 }
}

fun fuzzyMatch(user: String, target: String): Boolean {
    val norm: (String) -> String = { s ->
        s.trim().lowercase().replace(Regex("""[\s_'’\-]"""), "")
    }
    return norm(user) == norm(target)
}