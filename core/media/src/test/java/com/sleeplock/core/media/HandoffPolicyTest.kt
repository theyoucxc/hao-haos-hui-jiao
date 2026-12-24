package com.sleeplock.core.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HandoffPolicyTest {

    @Test
    fun defaultPolicyIsThirtyMinutes() {
        val d = HandoffPolicy.default()
        assertTrue(d is HandoffPolicy.Timed)
        assertEquals(30 * 60, (d as HandoffPolicy.Timed).seconds)
    }

    @Test
    fun presetsAre153045Minutes() {
        assertEquals(listOf(15 * 60, 30 * 60, 45 * 60), HandoffPolicy.PRESET_SECONDS)
    }

    @Test
    fun clampBounds() {
        assertEquals(60, HandoffPolicy.clampSeconds(10))
        assertEquals(12 * 60 * 60, HandoffPolicy.clampSeconds(99 * 60 * 60))
        assertEquals(600, HandoffPolicy.clampSeconds(600))
    }

    @Test
    fun afterCurrentTrackIsSingleton() {
        assertTrue(HandoffPolicy.AfterCurrentTrack === HandoffPolicy.AfterCurrentTrack)
    }
}