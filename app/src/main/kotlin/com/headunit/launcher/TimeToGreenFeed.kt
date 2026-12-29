package com.headunit.launcher

import android.os.SystemClock
import org.json.JSONObject
import java.net.URI
import javax.net.ssl.HttpsURLConnection

/**
 * Adapter for a vetted, region-scoped SPaT/MAP provider's normalized read-only HTTPS feed.
 * The URL is supplied by the app owner at build time after verifying the data contract.
 * No location, route, identifier, account data or API key is transmitted by the client.
 * No endpoint is bundled by default. Never substitute OSM or a simulated countdown.
 */
internal object TimeToGreenFeed {
    private val endpoint = BuildConfig.TIME_TO_GREEN_FEED_URL.trim().takeIf { it.isNotEmpty() }?.let {
        runCatching { URI(it) }.getOrNull()?.takeIf { uri ->
            uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null &&
                uri.rawQuery == null && uri.fragment == null && uri.port in listOf(-1, 443)
        }
    }
    val configured: Boolean get() = endpoint != null
    private const val MAX_BYTES = 131072

    fun fetch(): TimeToGreenPolicy.Snapshot? {
        val url = endpoint ?: return null
        val conn = try { url.toURL().openConnection() as HttpsURLConnection } catch (_: Exception) { return null }
        return try {
            conn.instanceFollowRedirects = false
            conn.useCaches = false
            conn.connectTimeout = 900
            conn.readTimeout = 900
            conn.requestMethod = "GET"
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Cache-Control", "no-cache")
            if (conn.responseCode != 200 || conn.contentLength > MAX_BYTES ||
                conn.contentType?.substringBefore(';')?.trim() != "application/json") return null
            val started = SystemClock.elapsedRealtime()
            val out = java.io.ByteArrayOutputStream()
            conn.inputStream.use { stream ->
                val buf = ByteArray(4096)
                while (true) {
                    if (SystemClock.elapsedRealtime() - started > 900L) return null
                    val n = stream.read(buf)
                    if (n < 0) break
                    if (out.size() + n > MAX_BYTES) return null
                    out.write(buf, 0, n)
                }
            }
            val wall = System.currentTimeMillis()
            val elapsed = SystemClock.elapsedRealtime()
            val root = JSONObject(out.toString("UTF-8"))
            if (root.getString("schema") != "nexdrive-spat-v1") return null
            val list = root.getJSONArray("signals")
            if (list.length() !in 1..512) return null
            val signals = (0 until list.length()).map { i ->
                val s = list.getJSONObject(i)
                TimeToGreenPolicy.Signal(
                    s.getString("id"), s.getDouble("stopLineLat"), s.getDouble("stopLineLon"),
                    s.getDouble("approachHeading"), s.getDouble("approachWidthM"), s.getString("phase"),
                    s.get("allMovementsSamePhase") == true, s.get("confirmed") == true,
                    s.getLong("observedEpochMs"), s.getLong("validUntilEpochMs"),
                    s.getLong("earliestGreenEpochMs"), s.getLong("latestGreenEpochMs")
                )
            }
            if (signals.map { it.id }.distinct().size != signals.size) return null
            TimeToGreenPolicy.Snapshot(signals, wall, elapsed)
        } catch (_: Exception) { null } finally { conn.disconnect() }
    }
}
