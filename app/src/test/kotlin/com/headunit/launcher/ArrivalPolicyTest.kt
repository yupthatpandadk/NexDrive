package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class ArrivalPolicyTest {
    private fun s(t: Long, remaining: Double, distance: Double = remaining,
                  speed: Double = 0.0, accuracy: Double = 5.0,
                  routeDistance: Double = 3.0, length: Double = 5000.0,
                  eligible: Boolean = true) =
        ArrivalPolicy.Sample(t, remaining, distance, routeDistance, accuracy, speed, length, eligible)

    @Test fun waitingAtRedLightNearDestinationDoesNotFinish() {
        val p = ArrivalPolicy()
        assertFalse(p.observe(s(1000, 270.0, 160.0, 8.0)))
        for (i in 2..180) assertFalse(p.observe(s(i * 1000L, 260.0, 150.0)))
    }

    @Test fun redLightTwentyMetresFromEndDoesNotComplete() {
        val p = ArrivalPolicy()
        assertFalse(p.observe(s(1000, 40.0, speed = 6.0)))
        assertFalse(p.observe(s(2000, 20.0, speed = 2.0)))
        for (i in 3..120) assertFalse(p.observe(s(i * 1000L, 20.0)))
    }

    @Test fun passingCloseToDestinationWithRouteLeftDoesNotFinish() {
        val p = ArrivalPolicy()
        for (i in 1..120) assertFalse(p.observe(s(i * 1000L, 1900.0, 12.0)))
    }

    @Test fun stationaryGpsDriftCannotArmAnArrival() {
        val p = ArrivalPolicy()
        assertFalse(p.observe(s(1000, 67.0, speed = 5.0)))
        assertFalse(p.observe(s(2000, 52.0)))
        // Even a series of small forward corrections cannot substitute for measured movement.
        for (i in 3..15) assertFalse(p.observe(s(i * 1000L, (52 - (i-2)*4).coerceAtLeast(5).toDouble())))
    }

    @Test fun impossibleSnapWhileWaitingCannotBeConfirmedByRepeatedFixes() {
        val p = ArrivalPolicy()
        assertFalse(p.observe(s(1000, 100.0)))
        for (i in 2..40) assertFalse(p.observe(s(i * 1000L, 5.0)))
    }

    @Test fun genuineApproachCompletesWithThreeIndependentGpsFixes() {
        val p = ArrivalPolicy()
        assertFalse(p.observe(s(1000, 90.0, speed = 10.0)))
        assertFalse(p.observe(s(2000, 62.0, speed = 10.0)))
        assertFalse(p.observe(s(3000, 39.0, speed = 7.0)))
        assertFalse(p.observe(s(4000, 22.0, speed = 4.0)))
        assertFalse(p.observe(s(4000, 22.0, speed = 4.0))) // duplicate
        assertFalse(p.observe(s(5000, 12.0, speed = 2.0)))
        assertFalse(p.observe(s(6000, 6.0)))
        assertTrue(p.observe(s(7000, 5.0)))
    }

    @Test fun poorAccuracyMissingStopsAndBadRouteMatchCannotConfirm() {
        val p = ArrivalPolicy()
        assertFalse(p.observe(s(1000, 38.0, speed = 6.0)))
        assertFalse(p.observe(s(2000, 14.0, speed = 6.0)))
        assertFalse(p.observe(s(3000, 12.0, accuracy = 80.0)))
        assertFalse(p.observe(s(4000, 10.0, accuracy = 0.0)))
        assertFalse(p.observe(s(5000, 8.0, eligible = false)))
        assertFalse(p.observe(s(6000, 7.0, routeDistance = 35.0)))
        assertFalse(p.observe(s(7000, 6.0, distance = 90.0)))
    }

    @Test fun gapAndMissingFixDoNotTurnATimerIntoArrival() {
        val p = ArrivalPolicy()
        assertFalse(p.observe(s(1000, 36.0, speed = 4.0)))
        assertFalse(p.observe(s(2000, 13.0, speed = 2.0)))
        p.invalidate()
        assertFalse(p.observe(s(60_000, 10.0)))
        assertFalse(p.observe(s(61_000, 10.0)))
        assertFalse(p.observe(s(62_000, 10.0)))
    }

    @Test fun switchingRouteResetsEvidence() {
        val p = ArrivalPolicy()
        assertFalse(p.observe(s(1000, 40.0, speed = 5.0)))
        assertFalse(p.observe(s(2000, 13.0, speed = 3.0)))
        p.reset()
        for (i in 3..10) assertFalse(p.observe(s(i * 1000L, 5.0)))
    }
}
