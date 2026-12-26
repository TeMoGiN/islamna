package com.temoogin.nadi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** مقارنة التفسيرين على آية واحدة: الضغط على «قارن التفسيرين» ثم الانتظار للنص. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TafsirCompareTest {

    @Test
    fun compare() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("nadi", android.content.Context.MODE_PRIVATE)
            .edit().putInt("accent_theme", 1).commit()
        val intent = Intent(app, TafsirActivity::class.java)
            .putExtra(TafsirActivity.EXTRA_SURAH, 2)
            .putExtra(TafsirActivity.EXTRA_AYAH, 255)
        val controller = Robolectric.buildActivity(TafsirActivity::class.java, intent).setup()
        val activity = controller.get()
        activity.findViewById<View>(R.id.btnTafsirCompare).performClick()

        val column = activity.findViewById<ViewGroup>(R.id.colCompare)
        var waited = 0
        while (column.childCount < 2 && waited < 6000) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(50)
            waited += 50
        }
        println("COMPARE children=${column.childCount} waited=$waited")
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(root.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(root.height, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, root.width, root.height)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        File("/tmp/render-test/tafsir-compare.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
