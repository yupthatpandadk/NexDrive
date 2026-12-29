package com.headunit.launcher

import org.junit.Test
import org.junit.Assert.*

class EvPlannerTest {
    private val buzz = EvProfile(77.0, 23.0, 170.0, 80, 15, 80)
    private fun station(id: Int, km: Double, kw: Int = 150) = EvCandidate(id, km, 1.0, 3.0, kw)
    @Test fun directTripNeedsNoStop() {
        val p = EvPlanner.plan(100.0, buzz, emptyList(), 8)!!
        assertTrue(p.stops.isEmpty()); assertTrue(p.arrive >= 15)
    }
    @Test fun longTripNeedsMultipleReachableStops() {
        val p = EvPlanner.plan(600.0, buzz, listOf(station(1,200.0), station(2,400.0), station(3,530.0)), 8)!!
        assertEquals(2, p.stops.size); assertTrue(p.arrive >= 15)
        assertTrue(p.stops.all { it.arrive >= 15 && it.kwh > 0 && it.minutes > 0 })
    }
    @Test fun impossibleGapDoesNotInventAPlan() {
        assertNull(EvPlanner.plan(600.0, buzz, listOf(station(1, 350.0)), 8))
        assertNull(EvPlanner.plan(600.0, buzz, listOf(station(1, 180.0), station(2,360.0)), 1))
    }
    @Test fun coldAndDetoursReduceRange() {
        assertTrue(EvProfile.weatherFactor(-10.0) > 1.0)
        assertEquals(1.0, EvProfile.weatherFactor(null), 0.0001)
        assertNull(EvPlanner.plan(220.0, buzz, emptyList(), 0))
    }
    @Test fun knownFasterChargerPreferred() {
        val p = EvPlanner.plan(350.0, buzz, listOf(station(1, 180.0,50),station(2,181.0,150)), 8)!!
        assertEquals(2, p.stops.single().station.id)
    }
}
