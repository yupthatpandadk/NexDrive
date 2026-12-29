package com.headunit.launcher

/** When charging stops are added by themselves on Android Auto. Pure sums, so they can be tested. */
internal object EvAutoPolicy {
    /** A battery already low can't keep the usual reserve on the way to its first charger: half of what's left is kept instead. */
    fun reserve(p: EvProfile): Int = minOf(p.reserve, p.start / 2)

    /**
     * Whether the battery lasts for [km], charging to the target at each of [chargers] (km from here, in order).
     * [slack]: percent let go of on a trip that already has chargers, so a small change doesn't plan them all again.
     */
    fun lasts(km: Double, chargers: List<Double>, p: EvProfile, slack: Int = 0): Boolean {
        if (!km.isFinite() || km < 0) return true
        val least = (if (chargers.isEmpty()) p.reserve else reserve(p)) - slack
        var pct = p.start.toDouble()
        var at = 0.0
        for (c in chargers.filter { it in 0.0..km }.sorted()) {
            pct -= p.used(c - at)
            if (pct < least) return false
            pct = maxOf(pct, p.target.toDouble())
            at = c
        }
        return pct - p.used(km - at) >= least
    }

    /** Asked about a charger from this far before it, until it's too late to go on past it calmly (metres). */
    const val ASK_FROM = 12_000.0
    const val ASK_UNTIL = 1_000.0
    fun askNow(metres: Double): Boolean = metres in 2_000.0..ASK_FROM

    /** What the car says, when it's a believable percentage (some cars send 0 for "not known"). */
    fun carPercent(v: Float?): Int? = v?.takeIf { it.isFinite() && it >= 1f && it <= 100f }?.let { Math.round(it) }
}
