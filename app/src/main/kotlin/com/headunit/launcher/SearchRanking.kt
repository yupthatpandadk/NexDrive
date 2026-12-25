package com.headunit.launcher

/** Text relevance before GPS proximity, and a named city becomes the centre of its own search. */
internal object SearchRanking {
    private val spaces = Regex("\\s+")
    private val settlementKinds = setOf("city", "town", "village", "hamlet", "suburb", "locality",
        "neighbourhood", "neighborhood", "place", "municipality", "municipalitysubdivision", "town / city", "village / area")

    fun normalized(text: String): String = text.trim().lowercase(java.util.Locale.ROOT).replace(spaces, " ")
    fun exactName(query: String, name: String): Boolean = normalized(query) == normalized(name)
    fun isSettlementKind(kind: String): Boolean = normalized(kind) in settlementKinds
    fun couldBeLocality(query: String): Boolean = normalized(query).let {
        it.length >= 3 && it.any { c -> c.isLetter() } && it.all { c -> c.isLetter() || c in " -'’" }
    }

    private fun distance(near: LL?, place: Place): Double = near?.let { Geo.dist(it, place.pos) } ?: 0.0
    private fun isLocality(place: Place): Boolean =
        place.locality || (place.sub.endsWith(" · offline") && isSettlementKind(place.sub.substringBefore(" · ")))

    /** Do not infer a city from a street prefix or business name. Resolve ambiguity with the current GPS position. */
    fun locality(query: String, near: LL?, places: List<Place>): Place? {
        if (!couldBeLocality(query)) return null
        return places.filter { isLocality(it) && exactName(query, it.name) }.minByOrNull { distance(near, it) }
    }

    private fun textTier(query: String, name: String): Int {
        val n = normalized(name)
        return when {
            n == query -> 0
            n.startsWith(query + " ") || n.startsWith(query + "-") -> 1
            n.startsWith(query) -> 2
            else -> 3
        }
    }

    /** A town from a towns-only lookup worth listing: its name is, or starts with, what was typed (not a loose or misspelt match). */
    fun isNamedTown(query: String, place: Place): Boolean = isLocality(place) && textTier(normalized(query), place.name) < 3

    private const val LOCAL_RADIUS_M = 25_000.0

    /** Evaluate before the pack truncates its candidate list. A known target town supersedes GPS for its vicinity. */
    fun packScore(query: String, place: Place, near: LL?, target: LL?, starts: Boolean): Double {
        val tier = textTier(normalized(query), place.name)
        val d = distance(target ?: near, place)
        val group = if (target == null) 0 else when {
            tier == 0 && isLocality(place) && d <= 5000 -> 0
            d <= LOCAL_RADIUS_M -> 1
            else -> 2
        }
        // Keep tiers independent of distance, even for countries spanning thousands of kilometres.
        return group * 1e9 + tier * 1e6 + (if (!starts && tier == 3) 100_000.0 else 0.0) + minOf(d / 1000.0, 999.0)
    }

    fun rank(query: String, near: LL?, online: List<Place>, offline: List<Place>): List<Place> {
        val q = normalized(query)
        if (q.isEmpty()) return emptyList()
        val all = ArrayList<Pair<Place, Int>>()
        fun add(p: Place, order: Int) {
            // Keep distinct named objects at the same coordinates (station, city, shop etc).
            // A GPX track is not interchangeable with a map search result.
            val i = all.indexOfFirst { (old, _) ->
                !old.web.startsWith("gpx:") && !p.web.startsWith("gpx:") &&
                    exactName(old.name, p.name) &&
                    Geo.dist(old.pos, p.pos) < (if (isLocality(old) && isLocality(p)) 1500.0 else 300.0)
            }
            if (i < 0) all += p to order
            else if (isLocality(p) && !isLocality(all[i].first)) all[i] = p to all[i].second
        }
        online.forEachIndexed { i, p -> add(p, i) }
        offline.forEachIndexed { i, p -> add(p, 1000 + i) }

        val anchor = locality(q, near, all.map { it.first })
        if (anchor != null) {
            fun group(p: Place): Int {
                val d = distance(anchor.pos, p)
                return when {
                    isLocality(p) && exactName(q, p.name) && d <= 5000 -> 0
                    d <= LOCAL_RADIUS_M -> 1
                    exactName(q, p.name) -> 2
                    else -> 3
                }
            }
            return all.sortedWith(compareBy<Pair<Place, Int>>(
                { group(it.first) }, { textTier(q, it.first.name) },
                { distance(anchor.pos, it.first) }, { it.second }
            )).map { it.first }.take(15)
        }

        // Without an identified locality, retain the usual nearby-first behaviour for ordinary street/shop searches,
        // but an exact name always outranks a longer prefix such as Randersvej.
        fun ownTown(p: Place): Boolean = p.sub.split(" · ").drop(1).any { t ->
            t.length >= 3 && t != "offline" && p.name.contains(t, ignoreCase = true)
        }
        val strong = all.filter { textTier(q, it.first.name) < 3 }.sortedWith(compareBy<Pair<Place, Int>>(
            { textTier(q, it.first.name) }, { if (ownTown(it.first)) 0 else 1 }, { distance(near, it.first) }, { it.second }
        ))
        fun farBy(p: Place): Int {
            val km = distance(near, p) / 1000.0
            return when { km < 30 -> 0; km < 150 -> 3; km < 500 -> 6; else -> 10 }
        }
        val rest = all.filter { textTier(q, it.first.name) == 3 }
            .sortedBy { if (it.second < 1000) it.second + farBy(it.first) else it.second }
        return (strong + rest).map { it.first }.take(15)
    }
}
