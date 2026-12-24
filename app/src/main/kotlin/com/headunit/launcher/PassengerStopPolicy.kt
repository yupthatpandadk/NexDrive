package com.headunit.launcher

/** Pure validation shared by the handset draft and the car's commit boundary. */
internal object PassengerStopPolicy {
    const val MAX_STOPS = 8

    fun canAdd(destination: Place, existing: List<Place>, place: Place): Boolean =
        existing.size < MAX_STOPS && isPlace(place) && !sameLocation(destination, place) &&
            existing.none { sameLocation(it, place) }

    fun valid(destination: Place, stops: List<Place>): Boolean =
        stops.size <= MAX_STOPS && stops.indices.all { i -> canAdd(destination, stops.take(i), stops[i]) }

    fun sameTrip(destination: Place, stops: List<Place>, otherDestination: Place, otherStops: List<Place>): Boolean =
        Geo.dist(destination.pos, otherDestination.pos) < 30.0 && stops == otherStops

    private fun isPlace(p: Place): Boolean =
        !p.web.startsWith("gpx:") && !p.web.startsWith("folder:") &&
            p.pos.lat in -90.0..90.0 && p.pos.lon in -180.0..180.0

    private fun sameLocation(a: Place, b: Place): Boolean = Geo.dist(a.pos, b.pos) < 15.0
}
