package com.sleeplock.core.task

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TaskSessionTest {
    private val bank = WordBank(listOf(
        Word("apple", "苹果"), Word("banana", "香蕉"), Word("cat", "猫"),
        Word("dog", "狗"), Word("egg", "鸡蛋"), Word("fish", "鱼"),
    ))

    @Test fun completesAfterCorrectAnswers() {
        val session = TaskSession.build(
            TaskPolicy(mathCount = 1, wordCount = 2), bank, emptyList(), Random(1)
        )
        var guard = 0
        while (!session.isCompleted() && guard < 100) {
            val cur = session.current()!!
            when (cur) {
                is MathItem -> session.submit(cur.correctAnswer!!)
                is WordItem -> session.submit(cur.word.word)
                else -> break
            }
            guard++
        }
        assertTrue("guard exceeded at ${session.snapshot().done}/${session.snapshot().total}", session.isCompleted())
    }

    @Test fun wrongAnswerImposesEscalatingWaitAndRotatesItem() {
        val session = TaskSession.build(
            TaskPolicy(mathCount = 0, wordCount = 2, retrySameOnWrong = false), bank, emptyList(), Random(2)
        )
        val first = session.current()
        val r1 = session.submit("definitely_wrong")
        assertTrue(r1 is TaskSession.SubmitResult.Wrong)
        assertEquals(30, (r1 as TaskSession.SubmitResult.Wrong).waitSeconds)
        session.tickSecond()
        assertEquals(29, session.snapshot().waitSeconds)
        // 冷却中提交无效
        val blocked = session.submit("anything")
        assertTrue(blocked is TaskSession.SubmitResult.Wrong)
        assertEquals(29, (blocked as TaskSession.SubmitResult.Wrong).waitSeconds)
        // retrySameOnWrong=false：换题（当前题沉底）
        assertTrue("expected rotation", session.current() != first)
    }

    @Test fun tierPoliciesScale() {
        assertEquals(0, TaskPolicy.forTier(1).total)
        assertEquals(4, TaskPolicy.forTier(2).total)
        assertEquals(15, TaskPolicy.forTier(3).total)
    }
}