package com.headunit.launcher

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/** A charging network you can pick in Settings › Fuel & charging, and the words its chargers go by in the map data. */
data class ChargeProvider(val id: String, val name: String, val match: List<String>)

/**
 * The charging networks you use (Settings › Fuel & charging › Charging providers): with any picked, charger searches and charging
 * stops only show theirs. None picked: every charger.
 */
object ChargeProviders {
    const val KEY = "evproviders"
    const val FAST_KEY = "evfastonly"
    /** Show chargers along the route as pins on the map. */
    const val ROUTE_KEY = "evroutechargers"
    /** Open Charge Map's free API key (optional): more chargers, with their network and power. */
    const val OCM_KEY = "ocmkey"
    fun tariffKey(provider: String, currency: String) = "evtariff_${provider}_${currency}"

    val all = listOf(
        ChargeProvider("tesla", "Tesla Supercharger", listOf("tesla", "supercharger")),
        ChargeProvider("clever", "Clever", listOf("clever")),
        ChargeProvider("ionity", "IONITY", listOf("ionity")),
        ChargeProvider("eon", "E.ON Drive", listOf("e.on", "eon drive", "e-on")),
        ChargeProvider("circlek", "Circle K", listOf("circle k", "circlek")),
        ChargeProvider("ok", "OK", listOf("ok a.m.b.a", "ok amba", "ok ladestander", "ok lader")),
        ChargeProvider("spirii", "Spirii", listOf("spirii")),
        ChargeProvider("monta", "Monta", listOf("monta")),
        ChargeProvider("ewii", "Ewii", listOf("ewii")),
        ChargeProvider("norlys", "Norlys", listOf("norlys")),
        ChargeProvider("q8", "Q8 / F24", listOf("q8", "f24")),
        ChargeProvider("allego", "Allego", listOf("allego")),
        ChargeProvider("fastned", "Fastned", listOf("fastned")),
        ChargeProvider("shell", "Shell Recharge", listOf("shell", "newmotion")),
        ChargeProvider("bp", "bp pulse", listOf("bp pulse", "bp chargemaster", "aral pulse")),
        ChargeProvider("total", "TotalEnergies", listOf("total")),
        ChargeProvider("enbw", "EnBW", listOf("enbw")),
        ChargeProvider("electra", "Electra", listOf("electra")),
        ChargeProvider("mer", "Mer", listOf("mer ", "mer-", "mer norway", "mer danmark", "mer sverige")),
        ChargeProvider("recharge", "Recharge", listOf("recharge infra", "recharge as")),
        ChargeProvider("vattenfall", "Vattenfall InCharge", listOf("vattenfall", "incharge")),
        ChargeProvider("gridserve", "Gridserve", listOf("gridserve")),
        ChargeProvider("instavolt", "InstaVolt", listOf("instavolt")),
        ChargeProvider("podpoint", "Pod Point", listOf("pod point", "pod-point")),
    )

    fun selected(prefs: Prefs): Set<String> = prefs.s(KEY, "").split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    fun setSelected(prefs: Prefs, ids: Set<String>) = prefs.put(KEY, ids.joinToString(","))
    fun fastOnly(prefs: Prefs): Boolean = prefs.b(FAST_KEY, false)
    /** Whether charger searches are narrowed at all. */
    fun filtering(prefs: Prefs): Boolean = selected(prefs).isNotEmpty() || fastOnly(prefs)

    /** "Clever, IONITY" for the settings row (or "Every network"). */
    fun summary(prefs: Prefs): String {
        val sel = selected(prefs)
        return if (sel.isEmpty()) L.t("Every network") else all.filter { it.id in sel }.joinToString(", ") { it.name }
    }

    /** Which picked network a charger belongs to, from its operator, brand and name (null when none matches). */
    fun providerOf(n: Nearby): ChargeProvider? {
        val hay = (" " + n.operator + " " + n.place.name + " ").lowercase()
        return all.firstOrNull { p -> p.match.any { hay.contains(it) } }
    }

    /** Whether to show [n] with the networks and "fast only" chosen. A charger whose power isn't known isn't hidden by "fast only". */
    fun allows(n: Nearby, prefs: Prefs): Boolean {
        val sel = selected(prefs)
        if (sel.isNotEmpty()) { val p = providerOf(n) ?: return false; if (p.id !in sel) return false }
        if (fastOnly(prefs) && n.kw in 1 until 50) return false
        return true
    }
}

/**
 * Charger locations from Open Charge Map (openchargemap.org: the open, worldwide register of chargers), with each one's network,
 * number of points and highest power. Needs a free API key (Settings › Fuel & charging).
 */
object OpenChargeMap {
    private const val BASE = "https://api.openchargemap.io/v3/poi/?output=json&compact=true&verbose=false"

    fun nearby(key: String, c: LL, radiusM: Int): List<Nearby> =
        fetch("$BASE&maxresults=120&latitude=${c.lat}&longitude=${c.lon}&distance=${radiusM / 1000.0}&distanceunit=KM&key=${enc(key)}", c)

    /** Chargers within [radiusM] metres of a line (the route ahead). */
    fun along(key: String, line: List<LL>, radiusM: Int): List<Nearby> {
        if (line.size < 2) return emptyList()
        return fetch("$BASE&maxresults=200&polyline=${enc(polyline(line))}&distance=${radiusM / 1000.0}&distanceunit=KM&key=${enc(key)}", line.first())
    }

    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")

    private fun fetch(url: String, from: LL): List<Nearby> {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 15000
        c.setRequestProperty("User-Agent", "NexDrive")
        try {
            if (c.responseCode !in 200..299) return emptyList()
            val arr = JSONArray(c.inputStream.bufferedReader().use { it.readText() })
            val out = ArrayList<Nearby>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val a = o.optJSONObject("AddressInfo") ?: continue
                val pos = LL(a.optDouble("Latitude"), a.optDouble("Longitude"))
                if (pos.lat.isNaN() || pos.lon.isNaN()) continue
                val op = o.optJSONObject("OperatorInfo")?.optString("Title").orEmpty().takeUnless { it.equals("(Unknown Operator)", true) || it == "null" }.orEmpty()
                var kw = 0.0; var points = o.optInt("NumberOfPoints", 0)
                val conns = o.optJSONArray("Connections")
                var connCount = 0
                if (conns != null) for (j in 0 until conns.length()) {
                    val cn = conns.getJSONObject(j)
                    kw = maxOf(kw, cn.optDouble("PowerKW", 0.0).takeUnless { it.isNaN() } ?: 0.0)
                    connCount += cn.optInt("Quantity", 1).coerceAtLeast(1)
                }
                if (points <= 0) points = connCount
                val title = a.optString("Title").ifBlank { op }.ifBlank { "Charging point" }
                val extra = ArrayList<String>()
                if (kw > 0) extra += "${Math.round(kw)} kW"
                if (points > 0) extra += "$points points"
                if (op.isNotBlank() && !title.contains(op, true)) extra += op
                val sub = listOf(a.optString("AddressLine1"), a.optString("Town")).filter { it.isNotBlank() && it != "null" }.joinToString(", ")
                out += Nearby(Place(title, sub, pos), Geo.dist(from, pos), extra.joinToString(" · "), operator = op, kw = Math.round(kw).toInt())
            }
            return out
        } finally { c.disconnect() }
    }

    /** Google's encoded polyline (what Open Charge Map takes for "along a line"). */
    private fun polyline(pts: List<LL>): String {
        val sb = StringBuilder(); var pLat = 0L; var pLon = 0L
        fun put(v: Long) { var x = if (v < 0) (v shl 1).inv() else v shl 1; while (x >= 0x20) { sb.append(((0x20 or (x and 0x1f).toInt()) + 63).toChar()); x = x shr 5 }; sb.append((x + 63).toInt().toChar()) }
        for (p in pts) {
            val la = Math.round(p.lat * 1e5); val lo = Math.round(p.lon * 1e5)
            put(la - pLat); put(lo - pLon); pLat = la; pLon = lo
        }
        return sb.toString()
    }

    /** [extra] chargers added to [base], leaving out any within 40 m of one already there (the same charger from two sources). */
    fun merge(base: List<Nearby>, extra: List<Nearby>): List<Nearby> {
        val out = ArrayList(base)
        for (n in extra) if (out.none { Geo.dist(it.place.pos, n.place.pos) < 40.0 }) out += n
        return out
    }
}
