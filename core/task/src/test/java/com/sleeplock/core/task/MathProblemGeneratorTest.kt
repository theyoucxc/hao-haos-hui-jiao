package com.sleeplock.core.task

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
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
                val ns = p.answer.toIntOrNull()
                assertTrue("answer not integer: prompt=" + p.prompt + " answer=" + p.answer, ns != null)
                val n = ns!!
                val root = sqrt(n.toDouble())
                val rounded = root.roundToInt()
                assertEquals("not a perfect square: prompt=" + p.prompt + " answer=" + p.answer + " root=" + root, rounded.toDouble(), root, 0.0001)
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