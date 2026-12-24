package com.sleeplock.core.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HandoffTimerTest {

    @Test
    fun tickCountsDownAndFiresAtZero() {
        val timer = HandoffTimer(3)
        assertTrue(timer.running)
        assertFalse(timer.tick())
        assertEquals(2, timer.remainingSeconds)
        assertFalse(timer.tick())
        assertEquals(1, timer.remainingSeconds)
        assertTrue(timer.tick())
        assertEquals(0, timer.remainingSeconds)
        assertTrue(timer.finished)
    }

    @Test
    fun tickingAFinishedTimerIsANo-op() {
        val timer = HandoffTimer(1)
        assertTrue(timer.tick())
        assertFalse(timer.tick())
        assertEquals(0, timer.remainingSeconds)
    }

    @Test
    fun resetRestartsCountdown() {
        val timer = HandoffTimer(1)
        timer.tick()
        timer.reset(5)
        assertEquals(5, timer.remainingSeconds)
        assertTrue(timer.running)
    }

    @Test
    fun negativeSecondsClampToZero() {
        val timer = HandoffTimer(-10)
        assertTrue(timer.finished)
        assertEquals(0, timer.remainingSeconds)
    }
}