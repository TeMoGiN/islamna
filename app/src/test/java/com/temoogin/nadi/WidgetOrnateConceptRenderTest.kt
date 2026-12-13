package com.temoogin.nadi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.LayoutInflater
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The three framed variants of the card, drawn at his widget size over a wallpaper
 * so the size and the ornament are seen as they would be. Concepts only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetOrnateConceptRenderTest {

    private val screenW = 720
    private val screenH = 1600
    private val cardW = 688
    private val cardH = 274
    private val left = 16
    private val top = 200

    private fun shot(layout: Int, name: String) {
        val app = RuntimeEnvironment.getApplication()
        val ctx = android.view.ContextThemeWrapper(app, R.style.Theme_Nadi)
        val card = LayoutInflater.from(ctx).inflate(layout, null, false)
        card.measure(
            View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(cardH, View.MeasureSpec.EXACTLY)
        )
        card.layout(0, 0, cardW, cardH)

        val bmp = Bitmap.createBitmap(screenW, screenH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, screenH.toFloat(),
                intArrayOf(0xFFDDE7DE.toInt(), 0xFFC3D3C7.toInt(), 0xFFB4C7B9.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, screenW.toFloat(), screenH.toFloat(), bg)
        val clock = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1F2C24.toInt(); textSize = 96f
        }
        c.drawText("٦:٢٥", 44f, 120f, clock)
        val cardBitmap = Bitmap.createBitmap(cardW, cardH, Bitmap.Config.ARGB_8888)
        card.draw(Canvas(cardBitmap))
        c.drawBitmap(cardBitmap, left.toFloat(), top.toFloat(), null)
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        File("/tmp/render-test").apply { mkdirs() }.resolve("$name-card.png").outputStream()
            .use { cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${screenW}x$screenH card=${cardW}x$cardH")
    }

    @Test
    fun theThreeFramedCards() {
        shot(R.layout.view_widget_ornate_a, "ornate-a")
        shot(R.layout.view_widget_ornate_b, "ornate-b")
        shot(R.layout.view_widget_ornate_c, "ornate-c")
    }
}
