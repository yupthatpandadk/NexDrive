package com.headunit.launcher

/** Which fuel price services' key fields Settings shows: only ones that can do something for this driver, so the page stays short. */
internal object FuelPriceKeyPolicy {
    /**
     * [country] is the country in use ("" when not known yet: every service is offered). [petrol] is false for an electric car that
     * doesn't show petrol stations. A service with a key [saved] always shows, so the key can be changed or removed.
     */
    fun shows(service: String, country: String, petrol: Boolean, saved: Boolean): Boolean =
        saved || (petrol && (country.isBlank() || country.equals(service, ignoreCase = true)))

    fun ukSaved(prefs: Prefs) = prefs.s(PreferenceKeys.FFID, "").isNotBlank() || prefs.s(PreferenceKeys.FFSECRET, "").isNotBlank()
    fun germanySaved(prefs: Prefs) = prefs.s(PreferenceKeys.TANKERKOENIG_KEY, "").isNotBlank()
    fun australiaSaved(prefs: Prefs) = prefs.s(PreferenceKeys.NSW_FUEL_KEY, "").isNotBlank() || prefs.s(PreferenceKeys.NSW_FUEL_SECRET, "").isNotBlank()

    /** Titles in the settings search that aren't on the page at the moment. */
    fun hiddenTitles(uk: Boolean, germany: Boolean, australia: Boolean): Set<String> = buildSet {
        if (!uk) addAll(listOf("Client ID", "Client secret", "Prices", "Spotted a wrong price?"))
        if (!germany) add("Tankerkönig key (Germany)")
        if (!australia) add("FuelCheck API key (Australia)")
    }
}
