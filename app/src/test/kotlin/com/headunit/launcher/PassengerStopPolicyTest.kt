package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class PassengerStopPolicyTest {
    private val destination = Place("Destination", "", LL(55.60, 11.70))
    private val charger = Place("Charger", "", LL(55.50, 11.60))
    private val restaurant = Place("Restaurant", "", LL(55.55, 11.65))

    @Test fun permitsOrderedStopsAndRemovingAllStops() {
        assertTrue(PassengerStopPolicy.valid(destination, listOf(charger, restaurant)))
        assertTrue(PassengerStopPolicy.valid(destination, listOf(restaurant, charger)))
        assertTrue(PassengerStopPolicy.valid(destination, emptyList()))
    }

    @Test fun sameDestinationWithChangedStopsIsNotTheSameTrip() {
        assertTrue(PassengerStopPolicy.sameTrip(destination, listOf(charger, restaurant), destination, listOf(charger, restaurant)))
        assertFalse(PassengerStopPolicy.sameTrip(destination, listOf(charger), destination, listOf(charger, restaurant)))
        assertFalse(PassengerStopPolicy.sameTrip(destination, listOf(charger, restaurant), destination, listOf(restaurant, charger)))
        assertFalse(PassengerStopPolicy.sameTrip(destination, listOf(charger), destination, emptyList()))
    }

    @Test fun rejectsDuplicateAndDestination() {
        assertFalse(PassengerStopPolicy.canAdd(destination, listOf(charger), charger.copy(name = "Same charger")))
        assertFalse(PassengerStopPolicy.valid(destination, listOf(charger, charger)))
        assertFalse(PassengerStopPolicy.valid(destination, listOf(destination)))
    }

    @Test fun rejectsNonPlacesAndInvalidCoordinates() {
        assertFalse(PassengerStopPolicy.valid(destination, listOf(charger.copy(web = "gpx:track"))))
        assertFalse(PassengerStopPolicy.valid(destination, listOf(charger.copy(web = "folder:places"))))
        assertFalse(PassengerStopPolicy.valid(destination, listOf(charger.copy(pos = LL(Double.NaN, 11.0)))))
    }

    @Test fun enforcesStopLimit() {
        val stops = (0 until 8).map { Place("Stop $it", "", LL(55.0 + it * 0.02, 11.0)) }
        assertTrue(PassengerStopPolicy.valid(destination, stops))
        assertFalse(PassengerStopPolicy.canAdd(destination, stops, charger))
        assertFalse(PassengerStopPolicy.valid(destination, stops + charger))
    }
}
