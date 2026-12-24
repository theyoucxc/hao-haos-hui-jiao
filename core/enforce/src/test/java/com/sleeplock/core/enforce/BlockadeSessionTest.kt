package com.sleeplock.core.enforce

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockadeSessionTest {

    private fun newSession(now: Long) =
        BlockadeSession(nowMillis = { now })

    @Test
    fun 'idle to armed to active'() {
        val s = newSession(10_000L)
        assertTrue(s.arm(20_000L, BlockadeTier.TIER_3))
        assertEquals(BlockadeState.ARMED, s.state)

        assertTrue(s.activate())
        assertEquals(BlockadeState.ACTIVE, s.state)
    }

    @Test
    fun 'late minutes measure whole minutes after close'() {
        val s = BlockadeSession(nowMillis = { 8_000L })
        s.arm(closeAt = 0L, tier = BlockadeTier.TIER_2)
        s.activate()
        // 晚 8 秒 → 0 分钟
        assertEquals(0, s.onUnlockAttempt())
    }

    @Test
    fun 'late minutes accumulate to full minutes'() {
        val s = BlockadeSession(nowMillis = { 130_000L })
        s.arm(closeAt = 0L, tier = BlockadeTier.TIER_2)
        s.activate()
        // 晚 2 分 10 秒 → 2 分钟
        assertEquals(2, s.onUnlockAttempt())
    }

    @Test
    fun 'unlock before close has zero late minutes'() {
        val s = BlockadeSession(nowMillis = { 5_000L })
        s.arm(closeAt = 10_000L, tier = BlockadeTier.TIER_1)
        s.activate()
        assertEquals(0, s.onUnlockAttempt())
    }

    @Test
    fun 'complete success settles once'() {
        val s = newSession(15_000L)
        s.arm(0L, BlockadeTier.TIER_2)
        s.activate()
        assertTrue(s.completeSuccess())
        assertEquals(NightOutcome.SUCCESS, s.outcome)
        assertEquals(BlockadeState.BYPASSED, s.state)
        assertFalse(s.completeSuccess())
        assertFalse(s.bypassWithEmergency())
    }

    @Test
    fun 'emergency bypass records breach'() {
        val s = newSession(15_000L)
        s.arm(0L, BlockadeTier.TIER_2)
        s.activate()
        assertTrue(s.bypassWithEmergency())
        assertEquals(NightOutcome.BREACH, s.outcome)
        assertFalse(s.completeSuccess())
    }

    @Test
    fun 'cannot settle while armed'() {
        val s = newSession(15_000L)
        s.arm(0L, BlockadeTier.TIER_1)
        assertFalse(s.completeSuccess())
        assertNull(s.outcome)
    }

    @Test
    fun 'reset clears everything'() {
        val s = newSession(15_000L)
        s.arm(0L, BlockadeTier.TIER_3)
        s.activate()
        s.bypassWithEmergency()
        s.reset()
        assertEquals(BlockadeState.IDLE, s.state)
        assertNull(s.outcome)
        assertEquals(0L, s.closeAtMillis)
    }
}