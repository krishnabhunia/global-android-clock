package com.krishna.globalclock.ui

import com.krishna.globalclock.AppVersion
import com.krishna.globalclock.core.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** A search hit: "Name · State · Country" and its coordinates. */
data class GeoCandidate(val label: String, val lat: Double, val lon: Double)

private suspend fun nominatimFetch(q: String, settlements: Boolean): String? =
    withContext(Dispatchers.IO) {
        try {
            val url = java.net.URL("https://nominatim.openstreetmap.org/search?q=" +
                    java.net.URLEncoder.encode(q, "UTF-8") +
                    "&format=jsonv2&addressdetails=1&limit=8&accept-language=en" +
                    if (settlements) "&featureType=settlement" else "")
            val c = url.openConnection() as java.net.HttpURLConnection
            c.connectTimeout = 5000; c.readTimeout = 5000
            c.setRequestProperty("User-Agent", AppVersion.USER_AGENT)
            if (c.responseCode != 200) { Logger.e("Geo", "nominatim HTTP ${c.responseCode}"); null }
            else c.inputStream.bufferedReader().readText()
        } catch (t: Throwable) { Logger.e("Geo", "nominatim fetch failed", t); null }
    }

/** Nominatim first (settlement pass, one unfiltered retry), ordered and 4-decimal deduped;
 *  falls back to the device geocoder; every failure degrades to an empty list. Moved from Kalam. */
suspend fun resolvePlaces(ctx: android.content.Context, name: String): Pair<String, List<GeoCandidate>> {
    if (name.isBlank()) return "none" to emptyList()
    nominatimFetch(name, true)?.let { first ->
        var cands = Geo.parseNominatim(first, true)
        if (cands.isEmpty())
            nominatimFetch(name, false)?.let { cands = Geo.parseNominatim(it, false) }
        if (cands.isNotEmpty()) {
            val seen = HashSet<String>()
            val ordered = Geo.order(cands).filter { seen.add(Geo.key(it.lat, it.lon)) }
            return "nominatim" to ordered.map {
                GeoCandidate(Geo.label(it.name, it.state, it.country), it.lat, it.lon) }
        }
    }
    return "geocoder" to withContext(Dispatchers.IO) {
        try {
            @Suppress("DEPRECATION")
            val list = android.location.Geocoder(ctx, Locale.ENGLISH).getFromLocationName(name, 5)
                ?: return@withContext emptyList()
            val seen = HashSet<String>()
            list.mapNotNull { a ->
                val la = a.latitude; val lo = a.longitude
                if (!seen.add(Geo.key(la, lo))) null
                else GeoCandidate(
                    Geo.label(a.locality ?: a.subAdminArea ?: a.featureName, a.adminArea, a.countryCode),
                    la, lo)
            }
        } catch (t: Throwable) { Logger.e("Geo", "forward geocode failed for '$name'", t); emptyList() }
    }
}
