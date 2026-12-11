package com.temoogin.nadi

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CitiesLoadTest {

    @Test
    fun loadTime() {
        val ctx = RuntimeEnvironment.getApplication()
        var t = System.nanoTime()
        val list = Cities.all(ctx)
        val first = (System.nanoTime() - t) / 1_000_000
        t = System.nanoTime()
        val again = Cities.all(ctx)
        val second = (System.nanoTime() - t) / 1_000_000
        t = System.nanoTime()
        val near = Cities.nearest(ctx, 25.2, 55.27)
        val nearMs = (System.nanoTime() - t) / 1_000_000
        println("CITIES load=${first}ms cached=${second}ms count=${list.size} nearest(${near?.name}, ${near?.country}) in ${nearMs}ms")
        println("COUNTRIES ${Cities.countries(ctx).size}  EGYPT=${Cities.inCountry(ctx, "مصر").size}  UAE=${Cities.inCountry(ctx, "الإمارات").size}")
    }
}
