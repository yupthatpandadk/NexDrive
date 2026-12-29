package com.headunit.launcher

import kotlin.math.*

/** Estimates only. SOC is entered by the driver; station power is not a reservation or live status. */
internal data class EvProfile(val battery: Double, val consumption: Double, val maxKw: Double,
    val start: Int, val reserve: Int, val target: Int) {
    fun used(km: Double) = km * consumption / battery
    companion object {
        // Simple optional scenario, not a vehicle-specific thermal model.
        fun weatherFactor(tempC: Double?) = if (tempC == null || !tempC.isFinite()) 1.0
            else 1.0 + ((15.0 - tempC).coerceAtLeast(0.0) * 0.006 + (tempC - 25.0).coerceAtLeast(0.0) * 0.004).coerceAtMost(0.25)
    }
}
internal data class EvCandidate(val id: Int, val offset: Double, val detourKm: Double, val detourMin: Double, val kw: Int)
internal data class EvStop(val station: EvCandidate, val arrive: Int, val chargeTo: Int, val kwh: Double, val minutes: Double)
internal data class EvPlan(val stops: List<EvStop>, val arrive: Int, val extraMinutes: Double) {
    val energy: Double get() = stops.sumOf { it.kwh }
}
internal object EvPlanner {
    private data class Path(val stops: List<EvStop>, val cost: Double)
    // Conservative generic charging curve; includes plug-in time. No claim about the actual car's curve.
    private fun chargeMinutes(p: EvProfile, from: Double, to: Double, kw: Int): Double {
        val power = min(p.maxKw, kw.toDouble())
        val cuts = listOf(0.0, 55.0, 80.0)
        var minutes = 4.0
        for ((i, low) in cuts.withIndex()) {
            val end = if (i == cuts.lastIndex) 100.0 else cuts[i+1]
            val pct = (min(to, end) - max(from, low)).coerceAtLeast(0.0)
            val fraction = when (i) { 0 -> 0.75; 1 -> 0.50; else -> 0.25 }
            minutes += pct / 100 * p.battery / (power * fraction) * 60
        }
        return minutes
    }
    fun plan(km: Double, p: EvProfile, candidates: List<EvCandidate>, maxStops: Int): EvPlan? {
        if (!km.isFinite() || km < 0 || p.battery !in 10.0..200.0 || p.consumption !in 5.0..100.0 ||
            p.maxKw !in 50.0..400.0 || p.start !in 1..100 || p.reserve !in 0..60 || p.target !in (p.reserve+1)..95) return null
        val direct = p.start - p.used(km)
        if (direct >= p.reserve) return EvPlan(emptyList(), floor(direct).toInt(), 0.0)
        val cap = maxStops.coerceIn(0, 8)
        if (cap == 0) return null
        val cs = candidates.filter { it.offset in 0.0..km && it.kw >= 50 && it.detourKm.isFinite() && it.detourKm >= 0 && it.detourMin.isFinite() && it.detourMin >= 0 }.sortedBy { it.offset }
        val dp = Array(cs.size) { arrayOfNulls<Path>(cap + 1) }
        var best: EvPlan? = null
        for (i in cs.indices) {
            val c = cs[i]
            fun add(previous: Path, previousOffset: Double, previousDetour: Double, charge: Int, count: Int) {
                val arrival = charge - p.used(c.offset - previousOffset + (previousDetour + c.detourKm) / 2)
                if (arrival < p.reserve || arrival >= p.target) return
                val time = chargeMinutes(p, arrival, p.target.toDouble(), c.kw)
                val cost = previous.cost + time + c.detourMin
                if (dp[i][count]?.let { it.cost <= cost } == true) return
                dp[i][count] = Path(previous.stops + EvStop(c, floor(arrival).toInt(), p.target, (p.target-arrival)/100*p.battery, time), cost)
            }
            add(Path(emptyList(), 0.0), 0.0, 0.0, p.start, 1)
            for (j in 0 until i) {
                if (cs[j].offset >= c.offset) continue
                for (n in 1 until cap) dp[j][n]?.let { add(it, cs[j].offset, cs[j].detourKm, p.target, n+1) }
            }
            for (n in 1..cap) {
                val path = dp[i][n] ?: continue
                val arrival = p.target - p.used(km - c.offset + c.detourKm/2)
                if (arrival >= p.reserve && (best?.extraMinutes ?: Double.POSITIVE_INFINITY) > path.cost)
                    best = EvPlan(path.stops, floor(arrival).toInt(), path.cost)
            }
        }
        return best
    }
}
