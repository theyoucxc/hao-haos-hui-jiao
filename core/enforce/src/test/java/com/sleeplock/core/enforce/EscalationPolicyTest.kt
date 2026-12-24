package com.sleeplock.core.enforce

import org.junit.Assert.assertEquals
import org.junit.Test

class EscalationPolicyTest {

    @Test
    fun twoBreachNightsEscalateOneTier() {
        assertEquals(
            BlockadeTier.TIER_3,
            EscalationPolicy.nextTier(BlockadeTier.TIER_2, 2, 0),
        )
    }

    @Test
    fun oneBreachNightKeepsTier() {
        assertEquals(
            BlockadeTier.TIER_2,
            EscalationPolicy.nextTier(BlockadeTier.TIER_2, 1, 0),
        )
    }

    @Test
    fun threeSuccessNightsDropOneTier() {
        assertEquals(
            BlockadeTier.TIER_1,
            EscalationPolicy.nextTier(BlockadeTier.TIER_2, 0, 3),
        )
    }

    @Test
    fun breachTakesPriorityOverSuccess() {
        assertEquals(
            BlockadeTier.TIER_3,
            EscalationPolicy.nextTier(BlockadeTier.TIER_2, 2, 5),
        )
    }

    @Test
    fun topTierCannotEscalateFurther() {
        assertEquals(
            BlockadeTier.TIER_3,
            EscalationPolicy.nextTier(BlockadeTier.TIER_3, 2, 0),
        )
    }

    @Test
    fun bottomTierCannotDropFurther() {
        assertEquals(
            BlockadeTier.TIER_1,
            EscalationPolicy.nextTier(BlockadeTier.TIER_1, 0, 9),
        )
    }

    @Test
    fun escalationDisabledKeepsTier() {
        assertEquals(
            BlockadeTier.TIER_2,
            EscalationPolicy.nextTier(BlockadeTier.TIER_2, 2, 3, escalationEnabled = false),
        )
    }
}
