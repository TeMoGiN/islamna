package com.temoogin.nadi

import android.content.Context

/** A place the app can compute for, held as coordinates so nothing needs the network. */
data class City(
    val country: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZone: String,
    /** ISO country code, used to pick the calculation method that country follows. */
    val code: String = "",
    val population: Int = 0,
    /** The place's name in its own script, so a search can match «Dubai» too. */
    val latin: String = ""
)

/**
 * The place list, bundled with the app.
 *
 * Every city in the world over 50,000 people, plus every administrative capital,
 * with its coordinates and the timezone that place actually uses: 10,950 places
 * in 244 countries. It is an asset, read once into memory, so choosing a place
 * and matching a device location both work with no network and no geocoding.
 *
 * Source and licence are on the sources screen: GeoNames, CC BY 4.0, with the
 * country names from the Unicode CLDR Arabic locale data.
 */
object Cities {

    private var cities: List<City>? = null
    private var byCountry: Map<String, List<City>>? = null

    @Synchronized
    fun all(context: Context): List<City> {
        cities?.let { return it }
        val app = context.applicationContext
        val loaded = try {
            val countryNames = HashMap<String, String>(300)
            app.assets.open("countries.tsv").bufferedReader().forEachLine { line ->
                val p = line.split('\t')
                if (p.size >= 2 && p[0].isNotEmpty()) countryNames[p[0]] = p[1]
            }
            val out = ArrayList<City>(11_000)
            app.assets.open("cities.tsv").bufferedReader().forEachLine { line ->
                val p = line.split('\t')
                if (p.size >= 7) {
                    val lat = p[3].toDoubleOrNull()
                    val lon = p[4].toDoubleOrNull()
                    if (lat != null && lon != null) {
                        out.add(
                            City(
                                country = countryNames[p[2]] ?: p[2],
                                name = p[0],
                                latitude = lat,
                                longitude = lon,
                                timeZone = p[5],
                                code = p[2],
                                population = p[6].toIntOrNull() ?: 0,
                                latin = p[1]
                            )
                        )
                    }
                }
            }
            out
        } catch (t: Throwable) {
            emptyList()
        }
        cities = loaded
        byCountry = loaded.groupBy { it.country }
        return loaded
    }

    /** Country names in Arabic, alphabetical. */
    fun countries(context: Context): List<String> = all(context).map { it.country }.distinct().sorted()

    /** The places of one country, biggest first, so the well-known ones come first. */
    fun inCountry(context: Context, country: String): List<City> {
        all(context)
        return (byCountry?.get(country) ?: emptyList()).sortedByDescending { it.population }
    }

    /** Alexandria if it is there, otherwise the first place: only a last resort now. */
    fun default(context: Context): City {
        val list = all(context)
        return list.firstOrNull { it.code == "EG" && it.name == "الإسكندرية" }
            ?: list.firstOrNull { it.code == "EG" }
            ?: list.firstOrNull()
            ?: City("مصر", "الإسكندرية", 31.2001, 29.9187, "Africa/Cairo", "EG", 5_000_000)
    }

    /** The closest place to a fix, by great-circle distance. Off the device. */
    fun nearest(context: Context, latitude: Double, longitude: Double): City? {
        var best: City? = null
        var bestDistance = Double.MAX_VALUE
        for (c in all(context)) {
            val d = distanceKm(latitude, longitude, c.latitude, c.longitude)
            if (d < bestDistance) {
                bestDistance = d
                best = c
            }
        }
        return best
    }

    /**
     * Places matching what he typed: the Arabic name, the name in its own script,
     * or the country. Biggest first, because that is what people mean.
     */
    fun search(context: Context, query: String, limit: Int = 60): List<City> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val out = ArrayList<City>(limit)
        for (c in all(context)) {
            if (c.name.contains(q, true) || c.latin.contains(q, true) || c.country.contains(q, true)) {
                out.add(c)
                if (out.size >= limit * 4) break
            }
        }
        // A name that starts with what he typed beats one that merely contains it,
        // so «دبي» puts دبي above «غلادبيك»; size only breaks ties.
        return out.sortedWith(
            compareByDescending<City> { it.name.startsWith(q, true) || it.latin.startsWith(q, true) }
                .thenByDescending { it.population }
        ).take(limit)
    }

    /** The biggest place in a device timezone, for a first run without a fix. */
    fun forTimeZone(context: Context, id: String?): City? {
        if (id.isNullOrEmpty()) return null
        return all(context).filter { it.timeZone == id }.maxByOrNull { it.population }
    }

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2)
        return 2 * 6371.0 * Math.asin(Math.min(1.0, Math.sqrt(a)))
    }
}
