package com.temoogin.nadi

import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetFitProbeTest {
    private val bandW = 688

    @Test
    fun probe() {
        val app = RuntimeEnvironment.getApplication()
        Prefs(app).setCity(Cities.default(app))
        val state = WidgetData.read(app)
        for (h in intArrayOf(260, 274, 320, 400, 520, 640)) {
            val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
            val host = FrameLayout(ctx)
            val view = PrayerWidgetProvider.build(ctx, state, h / 2).apply(ctx, host)
            view.measure(
                View.MeasureSpec.makeMeasureSpec(bandW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, bandW, h)
            val sb = StringBuilder("PROBE h=$h")
            val times = view.findViewById<View>(R.id.wTimes)
            sb.append(" times=${times.top}..${times.bottom}/${h}")
            for (id in intArrayOf(R.id.wFajrName, R.id.wFajrTime, R.id.wDhuhrTime, R.id.wAsrTime)) {
                val tv = view.findViewById<TextView>(id)
                sb.append(" ${app.resources.getResourceEntryName(id)}.w=${tv.width} lines=${tv.lineCount} h=${tv.height}")
            }
            for (id in intArrayOf(R.id.wLabel, R.id.wNextName, R.id.wNextTime, R.id.wCountdownLabel, R.id.wCountdown)) {
                val tv = view.findViewById<TextView>(id)
                sb.append(" ${app.resources.getResourceEntryName(id)}.w=${tv.width} lines=${tv.lineCount}")
            }
            val name = view.findViewById<TextView>(R.id.wNextName)
            val time = view.findViewById<TextView>(R.id.wNextTime)
            val label = view.findViewById<TextView>(R.id.wLabel)
            val rowEnd = minOf(name.right, time.right)
            sb.append(" headerSpan=${name.left}..${time.left} labelLeft=${label.left}")
            println(sb)
        }
    }
}
