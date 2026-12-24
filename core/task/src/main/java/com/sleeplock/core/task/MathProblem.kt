package com.sleeplock.core.task

import kotlin.random.Random

/** 三种难度，全部程序实时随机生成，不依赖内置题库（题库会被刷穿）。 */
enum class MathDifficulty { SIMPLE, MEDIUM, HARD }

data class MathProblem(
    val difficulty: MathDifficulty,
    val prompt: String,
    val answer: String,
)

object MathProblemGenerator {

    fun generate(difficulty: MathDifficulty, rng: Random = Random.Default): MathProblem = when (difficulty) {
        MathDifficulty.SIMPLE -> simple(rng)
        MathDifficulty.MEDIUM -> medium(rng)
        MathDifficulty.HARD -> hard(rng)
    }

    /** 简单：加减乘 2..12；除法保证整除。 */
    private fun simple(rng: Random): MathProblem {
        val op = rng.nextInt(4)
        val a = rng.nextInt(2, 13)
        if (op == 3) {
            val q = rng.nextInt(2, 10)
            val b = rng.nextInt(2, 11)
            return MathProblem(MathDifficulty.SIMPLE, "${a * b} ÷ $b = ?", q.toString())
        }
        val b = rng.nextInt(2, 13)
        return when (op) {
            0 -> MathProblem(MathDifficulty.SIMPLE, "$a + $b = ?", (a + b).toString())
            1 -> MathProblem(MathDifficulty.SIMPLE, "$a - $b = ?", (a - b).toString())
            else -> MathProblem(MathDifficulty.SIMPLE, "$a × $b = ?", (a * b).toString())
        }
    }

    /** 中等：两位数乘法 / 分数化简 / 一元一次方程。 */
    private fun medium(rng: Random): MathProblem {
        return when (rng.nextInt(3)) {
            0 -> {
                val a = rng.nextInt(12, 100)
                val b = rng.nextInt(11, 20)
                MathProblem(MathDifficulty.MEDIUM, "$a × $b = ?", (a * b).toString())
            }
            1 -> {
                var x = rng.nextInt(2, 12)
                var y = rng.nextInt(2, 12)
                while (gcd(x, y) != 1) { x = rng.nextInt(2, 12); y = rng.nextInt(2, 12) }
                val g = rng.nextInt(2, 13)
                MathProblem(MathDifficulty.MEDIUM, "化简 ${x * g}/${y * g}", "$x/$y")
            }
            else -> {
                val x = rng.nextInt(2, 13)
                val a = rng.nextInt(2, 6)
                if (rng.nextBoolean()) {
                    val b = rng.nextInt(1, 31)
                    MathProblem(MathDifficulty.MEDIUM, "解方程 ${a}x + $b = ${a * x + b}（求 x）", x.toString())
                } else {
                    val b = rng.nextInt(1, a * x)
                    MathProblem(MathDifficulty.MEDIUM, "解方程 ${a}x − $b = ${a * x - b}（求 x）", x.toString())
                }
            }
        }
    }

    /** 困难：带括号多步运算 / 百分比 / 完全平方。 */
    private fun hard(rng: Random): MathProblem {
        return when (rng.nextInt(3)) {
            0 -> {
                val a = rng.nextInt(2, 20)
                val b = rng.nextInt(1, 10)
                val c = rng.nextInt(2, 10)
                val d = rng.nextInt(1, 10)
                val inner = if (rng.nextBoolean()) a + b else a - b
                val op = if (inner == a + b) " + " else " − "
                MathProblem(MathDifficulty.HARD, "( $a$op$b ) × $c − $d = ?", (inner * c - d).toString())
            }
            1 -> {
                val x = rng.nextInt(20, 100)
                val pct = listOf(10, 15, 20, 25, 50).random(rng)
                val value = x * pct / 100.0
                val ans = if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
                MathProblem(MathDifficulty.HARD, "$x 的 $pct% 是多少？", ans)
            }
            else -> {
                val r = rng.nextInt(2, 21)
                MathProblem(MathDifficulty.HARD, "x² = ${r * r}，且 x > 0，求 x", r.toString())
            }
        }
    }

    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
}