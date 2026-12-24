package com.sleeplock.core.task

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 数学答案匹配：容忍 “x=5”“5。”“14.0”“2 / 3” 等输入形态。
 * 策略：从用户输入里抽出所有“数字/分数”候选，逐个与标准答案做数值比较。
 */
object MathAnswerMatcher {

    private val NUMBER_RE = Regex("""[+-]?\d+(?:\.\d+)?(?:\s*[/:：]\s*\d+)?""")

    fun matches(userInput: String, expected: String): Boolean {
        val candidates = NUMBER_RE.findAll(userInput).map { it.value }.toList()
        if (candidates.isEmpty()) return false
        val expectedValue = toValue(expected) ?: return false
        return candidates.any { c ->
            val v = toValue(c)
            v != null && closeEnough(v, expectedValue)
        }
    }

    /** 把 “2/3”“14.0”“-5” 转成 BigDecimal；非数值返回 null。 */
    private fun toValue(s: String): BigDecimal? {
        val t = s.trim().replace(" ", "").replace('，', '.').replace('：', '/').replace(":", "/")
        val parts = t.split("/")
        return try {
            if (parts.size == 2) {
                val n = parts[0].toBigDecimal()
                val d = parts[1].toBigDecimal()
                if (d.compareTo(BigDecimal.ZERO) == 0) null else n.divide(d, 9, RoundingMode.HALF_UP)
            } else {
                t.toBigDecimal()
            }
        } catch (e: NumberFormatException) { null }
    }

    private fun closeEnough(a: BigDecimal, b: BigDecimal): Boolean =
        (a - b).abs() <= BigDecimal("0.000001")
}