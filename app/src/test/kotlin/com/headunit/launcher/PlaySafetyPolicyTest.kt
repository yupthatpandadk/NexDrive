package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class PlaySafetyPolicyTest {
    @Test fun playAllowsOnlyRoadHazards() {
        for (kind in listOf("accident", "hazard", "breakdown", "traffic")) assertTrue(kind, PlaySafetyPolicy.reportAllowed(true, kind))
        for (kind in listOf("police", "camera", "alpr", "", "unknown")) {
            assertFalse(kind, PlaySafetyPolicy.reportAllowed(true, kind))
            assertTrue(kind, PlaySafetyPolicy.reportAllowed(false, kind))
        }
    }

    @Test fun oldAndUnknownHistoryExpires() {
        val now = 200L * 24 * 60 * 60 * 1000
        assertTrue(DataRetention.keep(now - DataRetention.MAX_AGE_MS + 1L, now))
        assertFalse(DataRetention.keep(now - DataRetention.MAX_AGE_MS, now))
        assertFalse(DataRetention.keep(0L, now))
        assertFalse(DataRetention.keep(now + 1L, now))
    }
}
