package com.sleeplock.core.task

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

class MathProblemGeneratorTest {
    private val rng = Random(42)

    @Test fun answersMatchThemselves() {
        repeat(300) {
            val p = MathProblemGenerator.generate(MathDifficulty.SIMPLE, rng)
            assertTrue("prompt=${p.prompt} answer=${p.answer}", MathAnswerMatcher.matches(p.answer, p.answer))
        }
    }

    @Test fun simpleDivisionIsExactInteger() {
        repeat(300) {
            val p = MathProblemGenerator.generate(MathDifficulty.SIMPLE, rng)
            if (p.prompt.contains("÷")) {
                assertTrue("division answer not integer: ${p.answer}", p.answer.toIntOrNull() != null)
            }
        }
    }

    @Test fun fractionAnswerIsReduced() {
        repeat(300) {
            val p = MathProblemGenerator.generate(MathDifficulty.MEDIUM, rng)
            if (p.prompt.startsWith("化简")) {
                val (n, d) = p.answer.split("/").map { it.toInt() }
                assertEquals(1, gcd(n, d))
            }
        }
    }

    @Test fun hardQuadraticsArePerfectSquares() {
        repeat(300) {
            val p = MathProblemGenerator.generate(MathDifficulty.HARD, rng)
            if (p.prompt.contains("x²")) {
                val n = Regex("""x² = (\d+)""").find(p.prompt)?.groupValues?.get(1)?.toIntOrNull()
                assertTrue("prompt lacks square number: " + p.prompt, n != null)
                val root = sqrt(n!!.toDouble())
                val r = root.roundToInt()
                assertEquals("square is not perfect: prompt=" + p.prompt, r.toDouble(), root, 0.0001)
                assertEquals("answer must equal sqrt: prompt=" + p.prompt + " answer=" + p.answer, r.toString(), p.answer)
            }
        }
    }

    @Test fun matcherToleratesMessyInput() {
        assertTrue(MathAnswerMatcher.matches("x = 5", "5"))
        assertTrue(MathAnswerMatcher.matches("5。", "5"))
        assertTrue(MathAnswerMatcher.matches("14.0", "14"))
        assertTrue(MathAnswerMatcher.matches("2 / 3", "2/3"))
        assertTrue(MathAnswerMatcher.matches("2", "2"))
        assertTrue(!MathAnswerMatcher.matches("3", "2"))
        assertTrue(!MathAnswerMatcher.matches("不知道", "2"))
    }

    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
}