package com.temoogin.nadi

import android.content.Context
import android.os.SystemClock
import android.util.TypedValue
import android.view.LayoutInflater
import android.widget.TextView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.appcompat.app.AppCompatDelegate

/** Where does the accent theme get lost? Activity theme vs an inflated view's context. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeDiagTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
    }

    @Test
    fun whereItBreaks() {
        for (night in listOf(false, true)) {
            AppCompatDelegate.setDefaultNightMode(
                if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
            Prefs(app).setDark(night)
            for (a in 0..2) {
                app.getSharedPreferences("nadi", Context.MODE_PRIVATE).edit()
                    .putInt("accent_theme", a).commit()
                val act = Robolectric.buildActivity(SectionsActivity::class.java).setup().get()
                val tv = TypedValue()
                val okA = act.theme.resolveAttribute(R.attr.nadiAccent, tv, true)
                val actColor = if (okA) tv.data and 0xFFFFFF else -1
                val ctx = act.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
                val v = ctx.inflate(R.layout.activity_backup, null).findViewById<TextView>(R.id.btnBackupImport)
                val tv2 = TypedValue()
                val okB = v.context.theme.resolveAttribute(R.attr.nadiAccent, tv2, true)
                val viewColor = if (okB) tv2.data and 0xFFFFFF else -1
                println(
                    "DIAG night=$night accent=$a pref=${Prefs(app).accent()} " +
                        "activityTheme=#%06X viewTheme=#%06X".format(actColor, viewColor)
                )
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
            }
        }
    }
}
