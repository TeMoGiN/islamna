package com.temoogin.nadi

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CitySearchTest {

    @Test
    fun searchFindsTheSamePlaceThreeWays() {
        val ctx = RuntimeEnvironment.getApplication()
        for (q in listOf("دبي", "Dubai", "الإمارات")) {
            val hits = Cities.search(ctx, q, 5)
            println("QUERY $q -> " + hits.joinToString { "${it.name}(${it.country})" })
            assertTrue("no hit for $q", hits.isNotEmpty())
        }
        val cairo = Cities.search(ctx, "القاهرة", 3).firstOrNull()
        println("CAIRO -> ${cairo?.name} / ${cairo?.latin} / ${cairo?.timeZone} / method=${CalcMethod.forCountry(cairo!!.code).label(ctx)}")
        val london = Cities.search(ctx, "London", 3).firstOrNull()
        println("LONDON -> ${london?.name} / ${london?.latin} / ${london?.timeZone} / method=${CalcMethod.forCountry(london!!.code).label(ctx)}")
        val nairobi = Cities.search(ctx, "Nairobi", 3).firstOrNull()
        println("NAIROBI -> ${nairobi?.name} / ${nairobi?.latin} / ${nairobi?.timeZone} / method=${CalcMethod.forCountry(nairobi!!.code).label(ctx)}")
    }
}
