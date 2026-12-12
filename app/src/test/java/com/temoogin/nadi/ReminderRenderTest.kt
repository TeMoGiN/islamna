package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The reminder card that lands before the adhan, as it is drawn. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReminderRenderTest {

    @Test
    fun theReminderCard() {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val view = LayoutInflater.from(ctx).inflate(R.layout.notification_reminder, null)
        view.findViewById<TextView>(R.id.tvNName).text = "العصر"
        view.findViewById<TextView>(R.id.tvNTime).text = "٣:٤٥ م"
        view.findViewById<TextView>(R.id.tvNWhen).text = ctx.getString(
            R.string.notif_reminder_in, TimeFormat.arabic(10)
        )
        val d = ctx.resources.displayMetrics.density
        val w = (360 * d).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        view.layout(0, 0, w, view.measuredHeight)
        val bmp = Bitmap.createBitmap(w, view.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0xFFF2F2F2.toInt()); view.draw(c)
        File("/tmp/render-test").apply { mkdirs() }.resolve("reminder-card.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT reminder-card h=" + view.measuredHeight)
    }
}
