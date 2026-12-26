package com.temoogin.nadi

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Every reciter that plays from everyayah.com must point at a folder that really
 * exists there. A one-letter slip in the folder name is silent in code and fatal on
 * the phone: every ayah of that reciter answers 404 and the screen says
 * «تعذّر التشغيل» while the same reciter works for anyone who never picks it.
 *
 * This is the bug of 21 Dec 2026: «محمد أيوب» was set to Muhammad_Ayoub_128kbps, and
 * the site's folder is Muhammad_Ayyoub_128kbps.
 *
 * The list below is the set of folders checked live on 21 Dec 2026 (HTTP 200/206 for
 * 001001.mp3). A new reciter needs its folder added here after the same check.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReciterSourceTest {

    private val verifiedFolders = setOf(
        "Minshawy_Teacher_128kbps",
        "Minshawy_Murattal_128kbps",
        "Minshawy_Mujawwad_192kbps",
        "Minshawy_Mujawwad_64kbps",
        "Muhammad_Ayyoub_128kbps",
        "warsh/warsh_yassin_al_jazaery_64kbps",
        "warsh/warsh_ibrahim_aldosary_128kbps",
        "warsh/warsh_Abdul_Basit_128kbps"
    )

    @Test
    fun everyEveryayahReciterPointsAtARealFolder() {
        val context = RuntimeEnvironment.getApplication()
        val broken = Reciters.all
            .filter { it.everyayah != null }
            .filter { it.everyayah !in verifiedFolders }
            .map { "${it.name} (${it.id}) -> ${it.everyayah}" }
        assertTrue(
            "reciters whose everyayah folder is not one of the checked folders: $broken",
            broken.isEmpty()
        )
    }

    /** The address itself, so a change of shape cannot slip through either. */
    @Test
    fun theAyoubAddressIsTheSitesOwn() {
        val context = RuntimeEnvironment.getApplication()
        val ayoub = Reciters.byId("ar.muhammadayyoub")
        assertTrue(
            "محمد أيوب must stream from Muhammad_Ayyoub_128kbps",
            Reciters.url(context, ayoub, 6, 1) ==
                "https://everyayah.com/data/Muhammad_Ayyoub_128kbps/006001.mp3"
        )
    }

    /** Adel's pick: مجوّد ١٩٢, under its own id, with the old id still meaning it. */
    @Test
    fun minshawiIsTheMujawwadRecording() {
        val context = RuntimeEnvironment.getApplication()
        val minshawi = Reciters.byId("ar.minshawi.mujawwad")
        assertTrue("the folder must be the mujawwad one", minshawi.everyayah == "Minshawy_Mujawwad_192kbps")
        assertTrue(
            "the address must be the site's own",
            Reciters.url(context, minshawi, 1, 1) ==
                "https://everyayah.com/data/Minshawy_Mujawwad_192kbps/001001.mp3"
        )
        assertTrue("the old id must still mean Minshawi", Reciters.byId("ar.minshawi").id == "ar.minshawi.mujawwad")
        assertTrue("the new id must not share a folder with the old one", minshawi.id != "ar.minshawi")
    }
}
