package com.sleeplock.core.enforce

import org.junit.Assert.assertEquals
import org.junit.Test

class EscalationPolicyTest {

    @Test
    fun 'two breach nights escalate one tier'() {
        assertEquals(
            BlockadeTier.TIER_3,
            EscalationPolicy.nextTier(BlockadeTier.TIER_2, 2, 0),
        )
    }

    @Test
    fun 'one breach night keeps tier'() {
        assertEquals(
            BlockadeTier.TIER_2,
            EscalationPolicy.nextTier(BlockadeTier.TIER_2, 1, 3),
        )
    }

    @Test
    fun 'three success nights drop one tier'() {
        assertEquals(
            BlockadeTier.TIER_1,
            EscalationPolicy.nextTier(BlockadeTier.TIER_2, 0, 3),
        )
    }

    @Test
    fun 'breach takes priority over success'() {
        assertEquals(
            BlockadeTier.TIER_3,
            EscalationPolicy.nextTier(BlockadeTier.TIER_2, 2, 5),
        )
    }

    @Test
    fun 'top tier cannot escalate further'() {
        assertEquals(
            BlockadeTier.TIER_3,
            EscalationPolicy.nextTier(BlockadeTier.TIER_3, 2, 0),
        )
    }

    @Test
    fun 'bottom tier cannot drop further'() {
        assertEquals(
            BlockadeTier.TIER_1,
            EscalationPolicy.nextTier(BlockadeTier.TIER_1, 0, 9),
        )
    }

    @Test
    fun 'escalation disabled keeps tier'() {
        assertEquals(
            BlockadeTier.TIER_2,
            EscalationPolicy.nextTier(BlockadeTier.TIER_2, 2, 3, escalationEnabled = false),
        )
    }
}