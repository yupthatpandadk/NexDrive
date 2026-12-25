package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Navigation links from Gemini / Google Assistant: "navigate to …" replaces the destination, "add a stop at …" doesn't. */
class ExternalLinksTest {
    @Test fun plainNavigationIsNotAStop() {
        val t = ExternalLinks.parse("geo:0,0?q=Googleplex")
        assertNotNull(t)
        assertFalse(t!!.addStop)
        assertEquals("Googleplex", t.query)
        assertFalse(ExternalLinks.parse("geo:0,0?q=coffee+shop&mode=w&intent=navigation")!!.addStop)
    }

    @Test fun addAStopByName() {
        // (the coordinates before the ? are where the car is, not the stop: the stop is what q names)
        val t = ExternalLinks.parse("geo:47.61594547836694,-122.20373173098756?q=575+Bellevue+Square,+Bellevue,+WA+98004&intent=add_a_stop")
        assertNotNull(t)
        assertTrue(t!!.addStop)
        assertNull(t.pos)
        assertEquals("575 Bellevue Square, Bellevue, WA 98004", t.query)
    }

    @Test fun addAStopByCoordinates() {
        val t = ExternalLinks.parse("geo:0,0?q=51.5007,-0.1246(Big+Ben)&intent=add_a_stop")
        assertNotNull(t)
        assertTrue(t!!.addStop)
        assertEquals(51.5007, t.pos!!.lat, 1e-6)
        assertEquals("Big Ben", t.name)
    }

    @Test fun sharedGoogleMapsWebLinkStillImportsDestination() {
        val t = ExternalLinks.parse("https://www.google.com/maps/search/?api=1&query=56.4600,10.0370")
        assertNotNull(t)
        assertEquals(56.4600, t!!.pos!!.lat, 1e-6)
        assertEquals(10.0370, t.pos!!.lon, 1e-6)
    }

    @Test fun sharedGoogleMapsPlaceTextStillImportsDestination() {
        val t = ExternalLinks.parse("Randers Station\nhttps://maps.google.com/?q=Randers+Station")
        assertNotNull(t)
        assertEquals("Randers Station", t!!.query)
    }

    @Test fun googleNavigationSchemeStillImportsDestination() {
        val t = ExternalLinks.parse("google.navigation:q=Randers+Station")
        assertNotNull(t)
        assertEquals("Randers Station", t!!.query)
    }
}
