package com.headunit.launcher

/** Google Play offers never carry an APK URL or checksum; only GitHub offers can use Updater. */
data class AppUpdateOffer(
    val version: String,
    val versionCode: Int,
    val releaseNotes: String = "",
    val githubUpdate: Updater.Update? = null,
) {
    companion object {
        fun github(update: Updater.Update) =
            AppUpdateOffer(update.version, 100 + update.build, update.releaseNotes, update)
    }
}

/** Shared, testable rules for when a phone may offer an update. */
object AppUpdatePolicy {
    fun isNewer(installedCode: Int, availableCode: Int): Boolean = availableCode > installedCode && availableCode > 0

    fun snoozed(versionCode: Int, snoozedCode: Int?, until: Long, now: Long): Boolean =
        versionCode == snoozedCode && until > now

    /** Play eligibility can change while the process remains alive; allow a fresh foreground check
     * without waiting half an hour. Continue respecting the user's auto-check preference. */
    fun autoCheckGapMs(play: Boolean): Long = if (play) 15_000L else 30 * 60_000L
    fun foregroundPollMs(play: Boolean): Long = if (play) 60_000L else 30 * 60_000L

    /** A snooze suppresses the automatic modal, not the available version in the settings UI. */
    fun shouldPrompt(versionCode: Int, snoozedCode: Int?, until: Long, now: Long, manual: Boolean): Boolean =
        manual || !snoozed(versionCode, snoozedCode, until, now)

    /** Automatic modal requires a known stationary speed. Manual opening permits an unavailable GPS fix. */
    fun safeToOffer(routePresent: Boolean, carConnected: Boolean, simulating: Boolean,
                    cruising: Boolean, speed: Double?, automatic: Boolean): Boolean {
        if (routePresent || carConnected || simulating || cruising) return false
        return if (speed == null) !automatic else speed.isFinite() && speed >= 0.0 && speed < 1.0
    }
}
