package com.temoogin.nadi

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The update check may be quiet, but it may not be silent about failing: the note it
 * leaves is what the home screen reads, and a build that is already the newest one
 * must be recognised as such instead of showing a button.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateCheckVisibleTest {

    @Test
    fun a_failed_check_is_written_down() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setUpdateCheckNote("failed")
        assertEquals("failed", Prefs(app).updateCheckNote())
        assertTrue("and it carries the moment", Prefs(app).updateCheckAt() > 0)
    }

    @Test
    fun the_installed_version_is_not_offered_to_itself() {
        val feed = JSONArray(
            """
            [
              {"tag_name":"v0.29.8","draft":false,"prerelease":false,
               "assets":[{"name":"islamna-nadi-0.29.8.apk","browser_download_url":"https://example/0.29.8.apk"}]},
              {"tag_name":"v0.29.7","draft":false,"prerelease":false,
               "assets":[{"name":"islamna-nadi-0.29.7.apk","browser_download_url":"https://example/0.29.7.apk"}]}
            ]
            """.trimIndent()
        )
        val newest = UpdateCheck.newestOfThisApp(feed, "0.29.8")
        assertEquals("the tag without its v, as the checker reads it", "0.29.8", newest?.first)
        assertTrue(
            "the same version must compare equal, so no banner is shown",
            UpdateCheck.compare(newest!!.first, "0.29.8") <= 0
        )
        val older = UpdateCheck.newestOfThisApp(feed, "0.29.7")
        assertTrue(
            "an older install must be offered the newer release",
            UpdateCheck.compare(older!!.first, "0.29.7") > 0
        )
    }
}
