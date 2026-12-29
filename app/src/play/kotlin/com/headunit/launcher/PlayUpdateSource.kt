package com.headunit.launcher

import android.content.Context
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Google Play alone decides availability for the installed app, account, track, device and rollout. */
object PlayUpdateSource {
    suspend fun check(ctx: Context): AppUpdateOffer? {
        val info = withTimeout(15_000L) {
            suspendCancellableCoroutine<com.google.android.play.core.appupdate.AppUpdateInfo> { continuation ->
                val task = AppUpdateManagerFactory.create(ctx.applicationContext).appUpdateInfo
                task.addOnSuccessListener { result ->
                    if (continuation.isActive) continuation.resume(result)
                }.addOnFailureListener { error ->
                    if (continuation.isActive) continuation.resumeWithException(error)
                }.addOnCanceledListener {
                    continuation.cancel()
                }
            }
        }
        when (info.updateAvailability()) {
            UpdateAvailability.UPDATE_NOT_AVAILABLE -> return null
            UpdateAvailability.UPDATE_AVAILABLE, UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> Unit
            else -> throw IllegalStateException("Google Play could not determine update availability")
        }
        val code = info.availableVersionCode()
        if (!AppUpdatePolicy.isNewer(BuildConfig.VERSION_CODE, code))
            throw IllegalStateException("Google Play returned an invalid update version")

        // Show availability immediately; release-note loading is independent of Play's answer.
        // Never infer an available Play update from GitHub or download an APK here.
        return AppUpdateOffer("1.0.$code", code)
    }

    /** Reviewed notes are keyed to the exact Play version code, never a generic GitHub release. */
    suspend fun notes(code: Int): String = withContext(Dispatchers.IO) { readReviewedNotes(code) }

    private fun readReviewedNotes(code: Int): String {
        if (Net.offline) return ""
        val repo = BuildConfig.UPDATE_REPO
        if (!repo.matches(Regex("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"))) return ""
        return try {
            val url = URL("https://raw.githubusercontent.com/$repo/main/docs/play-releases/$code.md")
            val c = url.openConnection() as HttpURLConnection
            c.connectTimeout = 4000
            c.readTimeout = 6000
            c.setRequestProperty("Accept", "text/plain")
            c.setRequestProperty("User-Agent", "NexDrive")
            try {
                if (c.responseCode != 200) "" else c.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    val chars = CharArray(8001)
                    var n = 0
                    while (n < chars.size) {
                        val count = reader.read(chars, n, chars.size - n)
                        if (count < 0) break
                        n += count
                    }
                    if (n > 8000) "" else String(chars, 0, n).trim()
                }
            } finally { c.disconnect() }
        } catch (_: Exception) { "" }
    }
}
