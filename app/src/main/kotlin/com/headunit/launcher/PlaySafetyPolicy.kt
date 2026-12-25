package com.headunit.launcher

/** Conservative Play-only policy. Emergency and road-hazard reporting remain available. */
object PlaySafetyPolicy {
    fun reportAllowed(play: Boolean, kind: String): Boolean =
        !play || kind in setOf("accident", "hazard", "breakdown", "traffic")
}
