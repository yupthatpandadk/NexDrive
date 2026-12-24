package com.headunit.launcher

internal enum class OfflineCoverage { NONE, COVERED, OUTSIDE, UNKNOWN }

/** Distinguishes a missing map or missing bounds from confirmed lack of coverage. */
internal object OfflineAreaBannerPolicy {
    const val OFFLINE_SECTION = 12

    fun initialSection(saved: Int, sectionCount: Int, openOfflineArea: Boolean): Int =
        (if (openOfflineArea) OFFLINE_SECTION else saved).coerceIn(0, (sectionCount - 1).coerceAtLeast(0))

    fun coverage(point: LL, bounds: List<DoubleArray?>): OfflineCoverage {
        if (bounds.isEmpty()) return OfflineCoverage.NONE
        if (!point.lat.isFinite() || !point.lon.isFinite() || point.lat !in -90.0..90.0 || point.lon !in -180.0..180.0) return OfflineCoverage.UNKNOWN
        var unknown = false
        for (box in bounds) {
            if (box == null || box.size != 4 || box.any { !it.isFinite() } ||
                box[0] !in -90.0..90.0 || box[2] !in -90.0..90.0 ||
                box[1] !in -180.0..180.0 || box[3] !in -180.0..180.0 ||
                box[0] >= box[2] || box[1] >= box[3]) {
                unknown = true
                continue
            }
            if (point.lat in box[0]..box[2] && point.lon in box[1]..box[3]) return OfflineCoverage.COVERED
        }
        return if (unknown) OfflineCoverage.UNKNOWN else OfflineCoverage.OUTSIDE
    }
}
