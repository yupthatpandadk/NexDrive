package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class FuelPriceKeyPolicyTest {
    private val services = listOf("GB", "DE", "AU")

    @Test fun electricCarSeesNone() {
        for (s in services) for (cc in listOf("DK", "GB", "")) assertFalse(FuelPriceKeyPolicy.shows(s, cc, petrol = false, saved = false))
    }

    @Test fun petrolCarSeesOnlyItsCountrysService() {
        assertEquals(listOf("DE"), services.filter { FuelPriceKeyPolicy.shows(it, "de", petrol = true, saved = false) })
        assertTrue(services.none { FuelPriceKeyPolicy.shows(it, "DK", petrol = true, saved = false) })
        assertTrue(services.all { FuelPriceKeyPolicy.shows(it, "", petrol = true, saved = false) })
    }

    @Test fun savedKeyCanAlwaysBeRemoved() {
        for (s in services) assertTrue(FuelPriceKeyPolicy.shows(s, "DK", petrol = false, saved = true))
    }

    @Test fun searchSkipsWhatIsHidden() {
        val hidden = FuelPriceKeyPolicy.hiddenTitles(uk = false, germany = true, australia = false)
        assertTrue("Client ID" in hidden && "FuelCheck API key (Australia)" in hidden)
        assertFalse("Tankerkönig key (Germany)" in hidden)
        assertTrue(FuelPriceKeyPolicy.hiddenTitles(uk = true, germany = true, australia = true).isEmpty())
    }
}
