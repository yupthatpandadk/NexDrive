package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class TimeToGreenPolicyTest {
    private val now = 1_800_000_000_000L
    private val elapsed = 100_000L
    // Fictional coordinates, test fixture only, no live data or actual signal prediction.
    private val vehicle = TimeToGreenPolicy.Vehicle(55.0 - 15.0 / 110574.0, 12.0, 2.0,
        0.1, 0.1, elapsed - 100, 0.0, 5.0, elapsed - 5000,
        55.0 - 25.0 / 110574.0, 12.0)
    private val signal = TimeToGreenPolicy.Signal("test-approach", 55.0, 12.0, 0.0, 12.0,
        "RED", true, true, now - 200, now + 3000, now + 12_000, now + 12_200)
    private fun snapshot(vararg signals: TimeToGreenPolicy.Signal) =
        TimeToGreenPolicy.Snapshot(signals.toList(), now, elapsed)
    private fun time(v: TimeToGreenPolicy.Vehicle = vehicle, s: TimeToGreenPolicy.Signal = signal) =
        TimeToGreenPolicy.seconds(v, snapshot(s), now, elapsed)

    @Test fun validStoppedSignal() { assertEquals(12, time()) }
    @Test fun noSourceNoCountdown() { assertNull(TimeToGreenPolicy.seconds(vehicle, null, now, elapsed)) }
    @Test fun wrongDirectionAndPassedStopLine() {
        assertNull(time(s = signal.copy(approachHeading = 180.0)))
        assertNull(time(v = vehicle.copy(lat = 55.0 + 5.0 / 110574.0)))
    }
    @Test fun tooFarAndAdjacentApproach() {
        assertNull(time(v = vehicle.copy(lat = 55.0 - 40.0 / 110574.0)))
        assertNull(time(v = vehicle.copy(lon = 12.0002)))
    }
    @Test fun poorGpsSpeedAndHeading() {
        assertNull(time(v = vehicle.copy(accuracyM = 8.0)))
        assertNull(time(v = vehicle.copy(speedAccuracyMs = 0.7)))
        assertNull(time(v = vehicle.copy(speedMs = 0.5)))
        assertNull(time(v = vehicle.copy(headingAccuracy = 25.0)))
        assertNull(time(v = vehicle.copy(headingElapsedMs = elapsed - 100_000L)))
        assertNull(time(v = vehicle.copy(fixElapsedMs = elapsed - 2000L)))
    }
    @Test fun staleFutureExpiredAndClockJump() {
        assertNull(time(s = signal.copy(observedEpochMs = now - 2000L)))
        assertNull(time(s = signal.copy(observedEpochMs = now + 1000L)))
        assertNull(time(s = signal.copy(validUntilEpochMs = now)))
        assertNull(TimeToGreenPolicy.seconds(vehicle, snapshot(signal), now + 1000L, elapsed))
        assertNull(TimeToGreenPolicy.seconds(vehicle.copy(fixElapsedMs = elapsed + 1900), snapshot(signal), now + 2000L, elapsed + 2000L))
    }
    @Test fun noSignalForOtherPhaseUnconfirmedOrLaneSpecific() {
        for (phase in listOf("GREEN", "AMBER", "UNKNOWN")) assertNull(time(s = signal.copy(phase = phase)))
        assertNull(time(s = signal.copy(allMovementsSamePhase = false)))
        assertNull(time(s = signal.copy(confirmed = false)))
        assertNull(time(s = signal.copy(latestGreenEpochMs = now + 13_000L)))
    }
    @Test fun conflictingCandidatesFailClosed() {
        assertNull(TimeToGreenPolicy.seconds(vehicle, snapshot(signal, signal.copy(id = "nearby", phase = "GREEN")), now, elapsed))
    }
    @Test fun noZeroOrGoCue() {
        assertNull(time(s = signal.copy(earliestGreenEpochMs = now + 4999L, latestGreenEpochMs = now + 4999L)))
        assertNull(time(s = signal.copy(earliestGreenEpochMs = now, latestGreenEpochMs = now)))
        assertNull(time(s = signal.copy(earliestGreenEpochMs = now + 61_000L, latestGreenEpochMs = now + 61_000L)))
    }
    @Test fun clockAdvancesWithoutIncreasingCountdown() {
        val s = snapshot(signal.copy(observedEpochMs = now, validUntilEpochMs = now + 3000L))
        assertEquals(12, TimeToGreenPolicy.seconds(vehicle, s, now, elapsed))
        val fresh = vehicle.copy(fixElapsedMs = elapsed + 900)
        assertEquals(11, TimeToGreenPolicy.seconds(fresh, s, now + 1000L, elapsed + 1000L))
    }
    @Test fun invalidNumbersCannotDisplay() {
        assertNull(time(v = vehicle.copy(accuracyM = Double.NaN)))
        assertNull(time(v = vehicle.copy(heading = Double.POSITIVE_INFINITY)))
        assertNull(time(s = signal.copy(approachWidthM = Double.NaN)))
        assertNull(time(s = signal.copy(earliestGreenEpochMs = Long.MIN_VALUE)))
    }
}
