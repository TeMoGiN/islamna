package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The three small adhan cards he asked to see, each drawn over the app's own home
 * screen at his metrics. Concepts only: the layouts they use are marked as such and
 * nothing in the app reads them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdhanCardConceptRenderTest {

    private val w = 720
    private val h = 1600

    private fun homeScreen(): View {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val host = FrameLayout(ctx)
        val screen = LayoutInflater.from(ctx).inflate(R.layout.activity_main, host, false)
        screen.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        screen.layout(0, 0, w, h)
        return screen
    }

    private fun shot(name: String, build: (android.content.Context, FrameLayout) -> Unit) {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val screen = homeScreen()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        screen.draw(canvas)
        // the card over it, in a frame the size of the screen
        val overlay = FrameLayout(ctx).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            addView(screen, FrameLayout.LayoutParams(w, h))
        }
        build(ctx, overlay)
        overlay.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        overlay.layout(0, 0, w, h)
        bmp.eraseColor(0)
        overlay.draw(canvas)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${w}x$h")
    }

    private fun card(
        ctx: android.content.Context,
        host: FrameLayout,
        layout: Int,
        gravity: Int,
        marginTop: Int = 0,
        marginBottom: Int = 0,
        side: Int = 14
    ) {
        val view = LayoutInflater.from(ctx).inflate(layout, host, false)
        val lp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        )
        lp.gravity = gravity
        lp.topMargin = marginTop
        lp.bottomMargin = marginBottom
        lp.marginStart = side
        lp.marginEnd = side
        host.addView(view, lp)
    }

    /** The update dialogs as the app now draws them, over the home screen. */
    @Test
    fun theAppDialogs() {
        shotDialog("dialog-latest", "أنت على آخر نسخة (0.28.2).")
        shotDialog("dialog-badfile", "الملف الذي نزل ليس نسخة صالحة من التطبيق، فلن يُعرَض تثبيته. ستُفتح صفحة التحديث لتنزيل النسخة من هناك وتثبيتها بنفسك.")
    }

    private fun shotDialog(name: String, body: String) {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val screen = homeScreen()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        screen.draw(canvas)
        canvas.drawColor(0x66000000)
        val card = LayoutInflater.from(ctx).inflate(R.layout.view_app_dialog, null, false)
        card.findViewById<android.widget.TextView>(R.id.dialogBody).text = body
        card.findViewById<android.widget.TextView>(R.id.dialogAction)
            .text = ctx.getString(R.string.update_close)
        val width = (w * 0.84f).toInt()
        card.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST)
        )
        card.layout(0, 0, width, card.measuredHeight)
        val x = (w - width) / 2
        val y = (h - card.measuredHeight) / 2
        canvas.save()
        canvas.translate(x.toFloat(), y.toFloat())
        card.draw(canvas)
        canvas.restore()
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    @Test
    fun theThreeCardsOverTheApp() {
        shot("adhan-card-1") { ctx, host ->
            card(ctx, host, R.layout.view_adhan_card_bottom, android.view.Gravity.BOTTOM, marginBottom = 26)
        }
        shot("adhan-card-2") { ctx, host ->
            card(ctx, host, R.layout.view_adhan_card_heads_up, android.view.Gravity.TOP, marginTop = 40)
        }
        // the card as the build will show it, with the words it will carry
        shot("adhan-notification") { ctx, host ->
            card(ctx, host, R.layout.view_adhan_card_heads_up, android.view.Gravity.TOP, marginTop = 40)
        }
        shot("adhan-card-3") { ctx, host ->
            val view = LayoutInflater.from(ctx).inflate(R.layout.view_adhan_card_center, host, false)
            val lp = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
            )
            lp.gravity = android.view.Gravity.CENTER
            host.addView(view, lp)
        }
    }
}
