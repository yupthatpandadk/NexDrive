package com.headunit.launcher

import android.content.Context

/** The GitHub flavour has no Google Play update service. */
object PlayUpdateSource {
    suspend fun check(ctx: Context): AppUpdateOffer? = null
    suspend fun notes(code: Int): String = ""
}
