package com.temoogin.nadi

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The feed is shared by more than one line: the app's own 0.x releases, the
 * abandoned com.temoogin.islamna 1.x releases, and a couple of one-off test tags.
 * Only the app's own line may be offered as an update.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateLineTest {

    private fun feed(vararg tags: String): JSONArray = JSONArray().apply {
        tags.forEach { put(JSONObject().put("tag_name", it).put("draft", false).put("prerelease", false)) }
    }

    @Test
    fun onlyTheAppsOwnLineIsConsidered() {
        val list = feed("v1.0.41", "v0.25.46", "app-v1.0.0", "nadi-v0.26.0", "v1.0.34")
        assertEquals("0.25.46", UpdateCheck.newestOfThisApp(list, "0.26.0")?.first)

        val withNewer = feed("v1.0.41", "v0.25.46", "v0.26.1", "app-v1.0.0")
        assertEquals("0.26.1", UpdateCheck.newestOfThisApp(withNewer, "0.26.0")?.first)
    }

    /** The real feed, with every tag that exists today. */
    @Test
    fun theRealFeedOffersTheNewestOwnRelease() {
        val list = feed(
            "v1.0.41", "v1.0.40", "v1.0.34", "app-v1.0.0", "nadi-v0.26.0",
            "v0.25.46", "v0.26.1", "v0.26.2", "v0.26.3"
        )
        assertEquals("0.26.3", UpdateCheck.newestOfThisApp(list, "0.26.2")?.first)
        assertEquals("0.26.3", UpdateCheck.newestOfThisApp(list, "0.26.3")?.first)
        // and never the debug-key fallback once a newer release-signed build exists
        assertEquals("0.26.3", UpdateCheck.newestOfThisApp(list, "0.26.1")?.first)
    }

    @Test
    fun theIslamnaLineAloneIsNoUpdate() {
        val list = feed("v1.0.41", "v1.0.40", "app-v1.0.0")
        assertEquals(null, UpdateCheck.newestOfThisApp(list, "0.26.1")?.first)
    }
}
