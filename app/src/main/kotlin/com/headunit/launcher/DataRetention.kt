package com.headunit.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Expire automatically recorded history on use, startup/restore and periodically while running.
 * Explicitly saved places, GPX tracks, routes, downloaded maps and user-controlled exports are not
 * automatically deleted. This cannot control external map/voice/relay providers' retention.
 */
object DataRetention {
    const val MAX_AGE_MS = 90L * 24 * 60 * 60 * 1000
    fun keep(at: Long, now: Long = System.currentTimeMillis()): Boolean =
        at > 0L && at <= now && now - at < MAX_AGE_MS

    private val timedLists = mapOf(
        PreferenceKeys.PLACES_RECENT to "at", PreferenceKeys.PLACES_SEEN to "at",
        PreferenceKeys.TRIPS to "e", PreferenceKeys.HABITS to "t", "journey_history" to "id"
    )

    fun prunePrefs(prefs: Prefs, now: Long = System.currentTimeMillis()) {
        for ((key, field) in timedLists) {
            val raw = prefs.s(key, "")
            if (raw.isBlank()) continue
            try {
                val old = JSONArray(raw)
                val kept = JSONArray()
                for (i in 0 until old.length()) old.optJSONObject(i)?.let {
                    if (keep(it.optLong(field), now)) kept.put(it)
                }
                if (kept.length() != old.length()) prefs.put(key, kept.toString())
            } catch (_: Exception) { prefs.put(key, "") }
        }
        for ((time, keys) in listOf(
            "startpos_at" to listOf(PreferenceKeys.STARTPOS),
            "last_location_at" to listOf(PreferenceKeys.LASTLAT, PreferenceKeys.LASTLON)
        )) if (!keep(prefs.s(time, "").toLongOrNull() ?: 0L, now)) {
            keys.forEach { prefs.put(it, "") }; prefs.put(time, "")
        }
        val parked = prefs.s(PreferenceKeys.PARKED_SPOT, "")
        if (parked.isNotBlank() && !keep(parked.split(',').getOrNull(2)?.toLongOrNull() ?: 0L, now))
            prefs.put(PreferenceKeys.PARKED_SPOT, "")
        val resume = prefs.s(PreferenceKeys.RESUME, "")
        if (resume.isNotBlank()) try {
            val o = JSONObject(resume)
            if (!keep(o.optLong("b", o.optLong("t")), now)) prefs.put(PreferenceKeys.RESUME, "{}")
        } catch (_: Exception) { prefs.put(PreferenceKeys.RESUME, "{}") }
        // Old reports cease to be usable after a few hours. Remove stale stored coordinates too.
        for ((key, timeIndex) in listOf(PreferenceKeys.REPORTS to 3, PreferenceKeys.POLICEREP to 2)) {
            val old = prefs.s(key, "")
            if (old.isNotBlank()) {
                prefs.put(key, old.split(';').filter {
                    val at = it.split(',').getOrNull(timeIndex)?.toLongOrNull() ?: 0L
                    keep(at, now) && now - at < 4 * 3_600_000L
                }.joinToString(";"))
            }
        }
    }

    fun diagnosticLines(raw: String, now: Long = System.currentTimeMillis()): List<String> =
        raw.lines().filter { keep(it.substringBefore('\t').toLongOrNull() ?: 0L, now) && '\t' in it }

    fun prune(ctx: Context, prefs: Prefs, now: Long = System.currentTimeMillis()) {
        prunePrefs(prefs, now)
        // File timestamps are local; no deleting unrelated downloaded or user-created content.
        for (name in listOf("lastcrash.txt", "lastfreeze.txt", "avgzones.json")) {
            val f = File(ctx.filesDir, name)
            if (f.isFile && !keep(f.lastModified(), now)) f.delete()
        }
        val diag = ctx.getSharedPreferences("diag", Context.MODE_PRIVATE)
        val edit = diag.edit()
        for (key in listOf("sound_log", "car_card_closes")) {
            val kept = diagnosticLines(diag.getString(key, "").orEmpty(), now)
            if (kept.isEmpty()) edit.remove(key).remove(key + "_at") else edit.putString(key, kept.joinToString("\n"))
        }
        edit.apply()
    }

    /** User-requested deletion of recorded history; saved places/routes and backups are separate. */
    fun clearHistory(ctx: Context, prefs: Prefs) {
        timedLists.keys.forEach { prefs.put(it, "") }
        listOf(PreferenceKeys.STARTPOS, PreferenceKeys.LASTLAT, PreferenceKeys.LASTLON,
            "startpos_at", "last_location_at", PreferenceKeys.PARKED_SPOT, PreferenceKeys.PLACE_PARKED,
            PreferenceKeys.RESUME, PreferenceKeys.REPORTS, PreferenceKeys.POLICEREP).forEach { prefs.put(it, "") }
        for (name in listOf("lastcrash.txt", "lastfreeze.txt", "avgzones.json")) File(ctx.filesDir, name).delete()
        ctx.getSharedPreferences("diag", Context.MODE_PRIVATE).edit().clear().apply()
    }
}
