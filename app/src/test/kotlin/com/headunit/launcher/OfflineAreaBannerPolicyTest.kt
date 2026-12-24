package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class OfflineAreaBannerPolicyTest {
    private val point = LL(55.45, 11.79)
    private val denmark = doubleArrayOf(54.5, 8.0, 57.8, 15.3)
    private val uk = doubleArrayOf(49.8, -8.7, 60.9, 1.8)

    @Test fun bannerAlwaysTargetsOfflineMapsNotSavedSettings() {
        assertEquals(12, OfflineAreaBannerPolicy.initialSection(3, 18, true))
        assertEquals(3, OfflineAreaBannerPolicy.initialSection(3, 18, false))
    }

    @Test fun downloadedCountryCoversPoint() {
        assertEquals(OfflineCoverage.COVERED, OfflineAreaBannerPolicy.coverage(point, listOf(uk, denmark)))
        assertEquals(OfflineCoverage.COVERED, OfflineAreaBannerPolicy.coverage(point, listOf(null, denmark)))
    }

    @Test fun missingOrCorruptBoundsAreNotProofOfBeingOutside() {
        assertEquals(OfflineCoverage.UNKNOWN, OfflineAreaBannerPolicy.coverage(point, listOf(uk, null)))
        assertEquals(OfflineCoverage.UNKNOWN, OfflineAreaBannerPolicy.coverage(point, listOf(doubleArrayOf(0.0, 0.0, 0.0, 0.0))))
        assertEquals(OfflineCoverage.UNKNOWN, OfflineAreaBannerPolicy.coverage(point, listOf(doubleArrayOf(Double.NaN, 0.0, 1.0, 1.0))))
    }

    @Test fun realOutsideAndNoDownloadsAreDifferent() {
        assertEquals(OfflineCoverage.OUTSIDE, OfflineAreaBannerPolicy.coverage(point, listOf(uk)))
        assertEquals(OfflineCoverage.NONE, OfflineAreaBannerPolicy.coverage(point, emptyList()))
    }
}
