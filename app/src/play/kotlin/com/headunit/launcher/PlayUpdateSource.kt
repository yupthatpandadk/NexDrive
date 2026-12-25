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
        if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) return null
        val code = info.availableVersionCode()
        if (!AppUpdatePolicy.isNewer(BuildConfig.VERSION_CODE, code)) return null

        // Version names follow the Play flavour's versionName = 1.0.<versionCode>.
        // Never get availability or an APK URL from GitHub.
        val notes = withContext(Dispatchers.IO) { readReviewedNotes(code) }
        return AppUpdateOffer("1.0.$code", code, notes)
    }

    /** Reviewed notes are keyed to the exact Play version code, never a generic GitHub release. */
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
