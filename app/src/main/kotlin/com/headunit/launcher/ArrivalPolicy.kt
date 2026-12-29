package com.headunit.launcher

/**
 * Arrival is based on independent, fresh hardware location samples, never a timer, animated
 * progress or a proximity-only shortcut. A route passing near its destination can still have
 * turns left to drive. All distances are metres along the actual route geometry.
 */
internal class ArrivalPolicy {
    data class Sample(
        val timeMs: Long,
        val remaining: Double,
        val endpointDistance: Double,
        val routeDistance: Double,
        val accuracy: Double,
        val speed: Double,
        val routeLength: Double,
        val eligible: Boolean
    )

    private var previous: Sample? = null
    private var observedApproach = false
    private var armed = false
    private var hits = 0
    private var firstHit = 0L
    private var lastHit = 0L

    private fun clearHits() {
        armed = false
        hits = 0
        firstHit = 0L
        lastHit = 0L
    }

    /** A bad or missing fix breaks confirmation, but cannot move the last trusted progress. */
    fun invalidate() { clearHits() }

    fun reset() {
        previous = null
        observedApproach = false
        clearHits()
    }

    fun observe(s: Sample): Boolean {
        val prior = previous
        // Ignore duplicate or out-of-order locations. Reusing the same GPS fix must never finish a route.
        if (s.timeMs <= 0L || (prior != null && s.timeMs <= prior.timeMs)) return false
        if (!s.eligible || !s.remaining.isFinite() || s.remaining < 0 ||
            !s.routeLength.isFinite() || s.routeLength <= 0 || s.remaining > s.routeLength + 1 ||
            !s.endpointDistance.isFinite() || s.endpointDistance < 0 ||
            !s.routeDistance.isFinite() || s.routeDistance !in 0.0..20.0 ||
            !s.accuracy.isFinite() || s.accuracy <= 0 || s.accuracy > 20.0 ||
            !s.speed.isFinite() || s.speed < 0) {
            clearHits()
            return false
        }
        // Reject abrupt progress changes (e.g. snapping to the end of a loop while stopped).
        // Keep the accepted baseline instead of making the next copy of the bad fix look valid.
        if (prior != null) {
            val seconds = ((s.timeMs - prior.timeMs) / 1000.0).coerceIn(0.0, 5.0)
            val advancing = s.speed > 0.8 || (prior.speed > 0.8 && seconds <= 2.5)
            val allowance = if (advancing) maxOf(25.0, maxOf(s.speed, prior.speed) * 1.8 * seconds + 15.0) else 12.0
            if (prior.remaining - s.remaining > allowance) {
                clearHits()
                return false
            }
        }
        previous = s
        val atEndpoint = s.remaining <= 15.0 && s.endpointDistance <= 20.0
        if (!atEndpoint) {
            // Route progress must actually enter the last approach, not simply be near the address.
            if (s.remaining > 150.0) observedApproach = false
            if (s.remaining > 15.0 && s.remaining <= 150.0 && s.endpointDistance <= 180.0) observedApproach = true
            clearHits()
            return false
        }
        // A red light followed by drifting GPS must not arm a new arrival confirmation. Enter the
        // endpoint while actually moving, or from the immediately preceding moving fix.
        val movingIn = s.speed > 0.8 || (prior != null && prior.speed > 0.8 && s.timeMs - prior.timeMs <= 2500L)
        val alreadyAtDestination = s.routeLength <= 25.0 && s.remaining <= 12.0 && s.endpointDistance <= 12.0
        if (hits > 0 && s.timeMs - lastHit > 5500L) clearHits()
        if (!armed) {
            armed = (observedApproach && movingIn) || alreadyAtDestination
            if (!armed) return false
        }
        if (hits == 0) firstHit = s.timeMs
        hits++
        lastHit = s.timeMs
        return hits >= 3 && s.timeMs - firstHit >= 1500L
    }
}
