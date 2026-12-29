package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class EvAutoPolicyTest {
    // 77 kWh at 23 kWh/100 km: about 30% for each 100 km
    private fun car(pct: Int) = EvProfile(77.0, 23.0, 170.0, pct, 20, 80)

    @Test fun shortTripNeedsNothing() = assertTrue(EvAutoPolicy.lasts(100.0, emptyList(), car(80)))
    @Test fun longTripNeedsAStop() = assertFalse(EvAutoPolicy.lasts(300.0, emptyList(), car(80)))
    @Test fun aChargerOnTheWayIsEnough() = assertTrue(EvAutoPolicy.lasts(300.0, listOf(150.0), car(80)))
    @Test fun aChargerTooFarAwayIsNot() = assertFalse(EvAutoPolicy.lasts(300.0, listOf(250.0), car(80)))
    @Test fun aChargerAlreadyPassedDoesNotCount() = assertFalse(EvAutoPolicy.lasts(300.0, listOf(-5.0), car(80)))
    @Test fun lowBatteryCanStillReachANearbyCharger() {
        assertFalse(EvAutoPolicy.lasts(60.0, emptyList(), car(15)))
        assertTrue(EvAutoPolicy.lasts(60.0, listOf(10.0), car(15)))
    }
    @Test fun smallChangesDoNotPlanAgain() {
        assertFalse(EvAutoPolicy.lasts(300.0, listOf(203.0), car(80)))
        assertTrue(EvAutoPolicy.lasts(300.0, listOf(203.0), car(80), slack = 5))
    }
    @Test fun asksWhileThereIsStillTimeToGoOn() {
        assertFalse(EvAutoPolicy.askNow(30_000.0)); assertTrue(EvAutoPolicy.askNow(10_000.0)); assertFalse(EvAutoPolicy.askNow(500.0))
    }
    @Test fun oddCarReadingsAreIgnored() {
        assertNull(EvAutoPolicy.carPercent(null)); assertNull(EvAutoPolicy.carPercent(0f))
        assertNull(EvAutoPolicy.carPercent(Float.NaN)); assertNull(EvAutoPolicy.carPercent(140f))
        assertEquals(64, EvAutoPolicy.carPercent(63.6f))
    }
}
