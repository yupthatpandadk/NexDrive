package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class SearchRankingTest {
    private val ringsted = LL(55.442, 11.790)
    private val randers = LL(56.460, 10.037)
    private val city = Place("Randers", "City · offline", randers, locality = true)
    private val slagelseStreet = Place("Randersvej", "Street · Slagelse · offline", LL(55.404, 11.359))
    private val copenhagenStreet = Place("Randersgade", "København", LL(55.706, 12.579))
    private val station = Place("Randers Station", "Station · Randers · offline", LL(56.46, 10.02))
    private val zoo = Place("Randers Regnskov", "Attraction · Randers · offline", LL(56.457, 10.03))

    @Test fun exactCityAndItsSurroundingsBeatNearerPrefixes() {
        val matches = SearchRanking.rank("  RANDERS ", ringsted, listOf(slagelseStreet, copenhagenStreet), listOf(station, zoo, city))
        assertEquals(city, matches.first())
        assertEquals(setOf(station, zoo), matches.drop(1).take(2).toSet())
        assertTrue(matches.indexOf(slagelseStreet) > matches.indexOf(station))
    }

    @Test fun distantTownFromTownsLookupBeatsAFullPageOfNearbyStreets() {
        val streets = (0 until 20).map { Place("Randersvej", "Slagelse $it", LL(55.40 + it * 0.01, 11.35)) }
        val town = Place("Randers", "Danmark", randers, locality = true)
        assertEquals(town, SearchRanking.rank("randers", ringsted, streets + town, emptyList()).first())
    }

    @Test fun townsLookupKeepsOnlyTownsThatMatchWhatWasTyped() {
        assertTrue(SearchRanking.isNamedTown("randers", city))
        assertTrue(SearchRanking.isNamedTown("rander", city))
        assertFalse(SearchRanking.isNamedTown("randers", slagelseStreet))
        assertFalse(SearchRanking.isNamedTown("randers", Place("Sanders", "", ringsted, locality = true)))
    }

    @Test fun offlineOnlyUsesSameRanking() {
        assertEquals(city, SearchRanking.rank("Randers", ringsted, emptyList(), listOf(slagelseStreet, station, city)).first())
    }

    @Test fun offlineCandidateSelectionKeepsDistantCityAndLocalAttractions() {
        val cityScore = SearchRanking.packScore("Randers", city, ringsted, randers, true)
        val stationScore = SearchRanking.packScore("Randers", station, ringsted, randers, true)
        val streetScore = SearchRanking.packScore("Randers", slagelseStreet, ringsted, randers, true)
        assertTrue(cityScore < stationScore)
        assertTrue(stationScore < streetScore)
        assertTrue(SearchRanking.packScore("Randers", city, ringsted, null, true) <
            SearchRanking.packScore("Randers", slagelseStreet, ringsted, null, true))
    }

    @Test fun exactNameAlsoWinsWhenProviderHasNoSettlementMetadata() {
        val untypedCity = Place("Randers", "Danmark", randers)
        assertEquals(untypedCity, SearchRanking.rank("Randers", ringsted, listOf(slagelseStreet, untypedCity), emptyList()).first())
        assertNull(SearchRanking.locality("Randers", ringsted, listOf(untypedCity, slagelseStreet)))
    }

    @Test fun ordinaryIdenticalStreetNamesStillPreferNearest() {
        val nearStreet = Place("Randersvej", "Slagelse", slagelseStreet.pos)
        val farStreet = Place("Randersvej", "Aarhus", LL(56.18, 10.21))
        assertEquals(nearStreet, SearchRanking.rank("Randersvej", ringsted, listOf(farStreet, nearStreet), listOf(city)).first())
    }

    @Test fun exactCityNotSilentlyRemovedByDuplicateOrColocatedPoi() {
        val onlineCity = Place("Randers", "Danmark", randers)
        val colocated = Place("Randers Museum", "Randers", randers)
        val result = SearchRanking.rank("Randers", ringsted, listOf(onlineCity, colocated), listOf(city, slagelseStreet))
        assertEquals(city, result.first())
        assertEquals(1, result.count { it.name == "Randers" })
        assertTrue(result.contains(colocated))
    }

    @Test fun sameNamedDifferentCitiesUseNearestCityAsAnchor() {
        val other = Place("Randers", "Town · offline", LL(55.48, 11.8), locality = true)
        assertEquals(other, SearchRanking.locality("Randers", ringsted, listOf(city, other)))
        assertEquals(other, SearchRanking.rank("Randers", ringsted, listOf(city, other), emptyList()).first())
    }

    @Test fun onlyActualSettlementCanAnchorAndAddressSearchIsNotACity() {
        assertNull(SearchRanking.locality("Randers", ringsted, listOf(station, slagelseStreet)))
        assertNull(SearchRanking.locality("Randersvej 12", ringsted, listOf(city)))
        assertTrue(SearchRanking.exactName("  AALBORG ", "Aalborg"))
        assertTrue(SearchRanking.exactName("  NØRRE   ÅBY ", "Nørre Åby"))
    }
}
