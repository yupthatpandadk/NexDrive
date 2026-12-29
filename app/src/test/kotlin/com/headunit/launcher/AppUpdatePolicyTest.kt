package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class AppUpdatePolicyTest {
    @Test fun onlyHigherPlayVersion() {
        assertFalse(AppUpdatePolicy.isNewer(5, 5))
        assertFalse(AppUpdatePolicy.isNewer(5, 4))
        assertFalse(AppUpdatePolicy.isNewer(5, -1))
        assertTrue(AppUpdatePolicy.isNewer(5, 6))
    }

    @Test fun snoozeIsSpecificToVersionAndExpires() {
        assertTrue(AppUpdatePolicy.snoozed(6, 6, 100, 99))
        assertFalse(AppUpdatePolicy.snoozed(7, 6, 100, 99))
        assertFalse(AppUpdatePolicy.snoozed(6, 6, 100, 100))
    }

    @Test fun playChecksAgainSoonInsteadOfWaitingHalfAnHour() {
        assertEquals(15_000L, AppUpdatePolicy.autoCheckGapMs(true))
        assertEquals(60_000L, AppUpdatePolicy.foregroundPollMs(true))
        assertEquals(30 * 60_000L, AppUpdatePolicy.autoCheckGapMs(false))
    }

    @Test fun snoozeOnlySuppressesSameVersionAutomaticPrompt() {
        assertFalse(AppUpdatePolicy.shouldPrompt(7, 7, 100, 99, false))
        assertTrue(AppUpdatePolicy.shouldPrompt(8, 7, 100, 99, false))
        assertTrue(AppUpdatePolicy.shouldPrompt(7, 7, 100, 100, false))
        assertTrue(AppUpdatePolicy.shouldPrompt(7, 7, 100, 99, true))
    }

    @Test fun onlyPromptWhenStationaryAndDisconnected() {
        assertTrue(AppUpdatePolicy.safeToOffer(false, false, false, false, 0.0, true))
        assertFalse(AppUpdatePolicy.safeToOffer(true, false, false, false, 0.0, true))
        assertFalse(AppUpdatePolicy.safeToOffer(false, true, false, false, 0.0, true))
        assertFalse(AppUpdatePolicy.safeToOffer(false, false, true, false, 0.0, true))
        assertFalse(AppUpdatePolicy.safeToOffer(false, false, false, true, 0.0, true))
        assertFalse(AppUpdatePolicy.safeToOffer(false, false, false, false, 15.0, true))
        assertFalse(AppUpdatePolicy.safeToOffer(false, false, false, false, null, true))
        assertTrue(AppUpdatePolicy.safeToOffer(false, false, false, false, null, false))
    }
}
