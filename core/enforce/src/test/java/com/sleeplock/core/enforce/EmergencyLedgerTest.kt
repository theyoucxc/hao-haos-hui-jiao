package com.sleeplock.core.enforce

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyLedgerTest {

    private val policy = EmergencyPolicy()

    @Test
    fun 'respects daily limit'() {
        var date = LocalDate.of(2026, 1, 1)
        val ledger = EmergencyLedger { date }

        assertTrue(ledger.canUse(policy))
        assertTrue(ledger.recordUse(policy))
        assertTrue(ledger.recordUse(policy))
        assertTrue(ledger.recordUse(policy))
        assertEquals(0, ledger.remaining(policy))
        assertFalse(ledger.canUse(policy))
        assertFalse(ledger.recordUse(policy))
        assertEquals(0, ledger.remaining(policy))
    }

    @Test
    fun 'resets on new day'() {
        var date = LocalDate.of(2026, 1, 1)
        val ledger = EmergencyLedger { date }
        repeat(3) { ledger.recordUse(policy) }
        assertEquals(0, ledger.remaining(policy))

        date = LocalDate.of(2026, 1, 2)
        assertEquals(3, ledger.remaining(policy))
        assertTrue(ledger.canUse(policy))
    }

    @Test
    fun 'custom limit'() {
        val one = EmergencyPolicy(dailyLimit = 1)
        val ledger = EmergencyLedger { LocalDate.of(2026, 1, 1) }
        assertTrue(ledger.recordUse(one))
        assertFalse(ledger.recordUse(one))
    }
}