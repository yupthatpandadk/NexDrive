package com.headunit.launcher

import kotlin.math.*

/** Pure fail-closed policy. The map's traffic-light POIs are NOT signal timing data. */
internal object TimeToGreenPolicy {
    data class Vehicle(
        val lat: Double, val lon: Double, val accuracyM: Double,
        val speedMs: Double, val speedAccuracyMs: Double, val fixElapsedMs: Long,
        val heading: Double, val headingAccuracy: Double, val headingElapsedMs: Long,
        val headingLat: Double, val headingLon: Double
    )
    data class Signal(
        val id: String, val lat: Double, val lon: Double, val approachHeading: Double,
        val approachWidthM: Double, val phase: String, val allMovementsSamePhase: Boolean,
        val confirmed: Boolean, val observedEpochMs: Long, val validUntilEpochMs: Long,
        val earliestGreenEpochMs: Long, val latestGreenEpochMs: Long
    )
    data class Snapshot(val signals: List<Signal>, val receivedEpochMs: Long, val receivedElapsedMs: Long)

    private fun coordinate(lat: Double, lon: Double) = lat.isFinite() && lon.isFinite() &&
        lat in -80.0..80.0 && lon in -180.0..180.0

    private fun delta(lat: Double, lon: Double, fromLat: Double, fromLon: Double): Pair<Double, Double> {
        val x = ((lon - fromLon + 540.0) % 360.0 - 180.0) * 111320 * cos(Math.toRadians(fromLat))
        val y = (lat - fromLat) * 110574
        return x to y
    }
    private fun angle(a: Double, b: Double) = abs((a - b + 540.0) % 360.0 - 180.0)

    fun stopped(v: Vehicle?, now: Long): Boolean {
        if (v == null || !coordinate(v.lat, v.lon) || !coordinate(v.headingLat, v.headingLon)) return false
        if (v.fixElapsedMs <= 0 || v.headingElapsedMs <= 0 ||
            now - v.fixElapsedMs !in 0L..1800L || now - v.headingElapsedMs !in 0L..90_000L ||
            v.headingElapsedMs > v.fixElapsedMs) return false
        if (v.accuracyM !in 0.1..5.0 || v.speedMs !in 0.0..0.25 ||
            v.speedAccuracyMs !in 0.0..0.25 || !(v.heading >= 0.0 && v.heading < 360.0) ||
            v.headingAccuracy !in 0.0..15.0) return false
        val (dx, dy) = delta(v.lat, v.lon, v.headingLat, v.headingLon)
        return hypot(dx, dy) <= 45.0
    }

    private fun matches(v: Vehicle, s: Signal): Boolean {
        if (!coordinate(s.lat, s.lon) || !(s.approachHeading >= 0.0 && s.approachHeading < 360.0) ||
            s.approachWidthM !in 3.0..20.0 || angle(v.heading, s.approachHeading) + v.headingAccuracy > 30.0) return false
        val (east, north) = delta(v.lat, v.lon, s.lat, s.lon)
        val heading = Math.toRadians(s.approachHeading)
        val before = -(east * sin(heading) + north * cos(heading))
        val side = abs(east * cos(heading) - north * sin(heading))
        // Locate the whole reported accuracy circle upstream of the stop line within its vehicle approach.
        return before - v.accuracyM >= 1.0 && before + v.accuracyM <= 30.0 &&
            side + v.accuracyM <= s.approachWidthM / 2.0
    }

    /** Advisory only, never a green/go instruction. No countdown close to the earliest change. */
    fun seconds(v: Vehicle?, snapshot: Snapshot?, nowEpoch: Long, nowElapsed: Long): Int? {
        if (!stopped(v, nowElapsed) || v == null || snapshot == null) return null
        val age = nowElapsed - snapshot.receivedElapsedMs
        if (age !in 0L..1800L || abs((nowEpoch - snapshot.receivedEpochMs) - age) > 250L) return null
        val candidates = snapshot.signals.filter { matches(v, it) }
        val s = candidates.singleOrNull() ?: return null
        if (s.id.isBlank() || s.phase != "RED" || !s.allMovementsSamePhase || !s.confirmed) return null
        val now = snapshot.receivedEpochMs + age
        if (s.observedEpochMs !in (now - 1800L)..now ||
            s.validUntilEpochMs !in (now + 1L)..(s.observedEpochMs + 5000L) ||
            s.earliestGreenEpochMs !in (now + 5000L)..(now + 60_000L) ||
            s.latestGreenEpochMs !in s.earliestGreenEpochMs..(s.earliestGreenEpochMs + 500L)) return null
        val remaining = s.earliestGreenEpochMs - now // hide before a signal changes; never show zero
        return ceil(remaining / 1000.0).toInt()
    }
}
