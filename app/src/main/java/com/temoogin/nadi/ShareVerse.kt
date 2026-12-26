package com.temoogin.nadi

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * مشاركة آية كصورة: the verse drawn as one card, with its surah above it and the app
 * under it, then handed to whatever app he shares with. Nothing is uploaded anywhere; the
 * picture is written to the app's own cache and passed to the share sheet.
 *
 * The card keeps the day colours whatever the phone's theme is: a picture travels to other
 * phones, and it should look the same on all of them.
 */
object ShareVerse {

    private const val WIDTH = 1080
    private const val PADDING = 72f
    private const val PAPER = "#FBF4E3"
    private const val INK = "#15201A"
    private const val GOLD = "#C9A24B"
    private const val GOLD_DEEP = "#8A6A28"
    private const val SOFT = "#5E6F65"

    /** Draw the verse of [surah]:[ayah] and open the share sheet with it. */
    fun share(activity: Activity, surah: Int, ayah: Int) {
        val verse = Quran.ayahs(activity, surah)?.getOrNull(ayah - 1)
        val name = Quran.index(activity).firstOrNull { it.number == surah }?.name
        if (verse.isNullOrBlank() || name.isNullOrBlank()) {
            android.widget.Toast.makeText(
                activity, activity.getString(R.string.share_verse_failed),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        try {
            val bitmap = render(activity, verse, name, ayah)
            val folder = File(activity.cacheDir, "shared").apply { mkdirs() }
            val file = File(folder, "ayah-$surah-$ayah.png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()

            val authority = authorityOf(activity) ?: run {
                android.widget.Toast.makeText(
                    activity, activity.getString(R.string.share_verse_failed),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                return
            }
            val uri = FileProvider.getUriForFile(activity, authority, file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    activity.getString(
                        R.string.share_verse_caption, name, TimeFormat.arabic(ayah)
                    )
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            activity.startActivity(
                Intent.createChooser(send, activity.getString(R.string.share_verse))
            )
        } catch (t: Throwable) {
            android.widget.Toast.makeText(
                activity, activity.getString(R.string.share_verse_failed),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * The file provider this edition declares. The two editions do not carry the same one:
     * the full edition's is the update provider, the memorial edition's is the share
     * provider, so the authority is asked for rather than assumed.
     */
    private fun authorityOf(activity: Activity): String? {
        val info = activity.packageManager
            .getPackageInfo(activity.packageName, android.content.pm.PackageManager.GET_PROVIDERS)
        return info.providers
            ?.firstOrNull { it.name == "androidx.core.content.FileProvider" }
            ?.authority
    }

    private fun render(activity: Activity, verse: String, surahName: String, ayah: Int): Bitmap {
        val face = QuranFonts.faceFor(
            activity, Prefs(activity).quranScript(), Prefs(activity).quranFont()
        ) ?: Typeface.SERIF

        val versePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(INK)
            textSize = 56f
            typeface = face
            isSubpixelText = true
        }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(GOLD_DEEP)
            textSize = 38f
            typeface = Typeface.create(face, Typeface.BOLD)
        }
        val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(SOFT)
            textSize = 28f
            typeface = Typeface.create(face, Typeface.NORMAL)
        }

        val inner = (WIDTH - 2 * PADDING).toInt()
        val layout = StaticLayout.Builder
            .obtain(verse, 0, verse.length, versePaint, inner)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(0f, 1.45f)
            .setIncludePad(false)
            .build()

        val nameHeight = namePaint.fontMetrics.run { descent - ascent }
        val footHeight = footPaint.fontMetrics.run { descent - ascent }
        val top = 96f
        val height = (top + nameHeight + 40f + layout.height + 52f + footHeight + 14f + footHeight + top).toInt()

        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor(PAPER))

        // Two hairlines, the way the app's own cards are framed: a gold rule and a
        // thinner one inside it.
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor(GOLD)
        }
        val outer = 30f
        frame.strokeWidth = 5f
        canvas.drawRoundRect(RectF(outer, outer, WIDTH - outer, height - outer), 34f, 34f, frame)
        frame.strokeWidth = 2f
        canvas.drawRoundRect(
            RectF(outer + 16f, outer + 16f, WIDTH - outer - 16f, height - outer - 16f),
            24f, 24f, frame
        )

        var y = top
        val nameText = activity.getString(R.string.share_verse_surah, surahName)
        canvas.drawText(
            nameText, (WIDTH - namePaint.measureText(nameText)) / 2f,
            y - namePaint.fontMetrics.ascent, namePaint
        )
        y += nameHeight + 40f

        canvas.save()
        canvas.translate(PADDING, y)
        layout.draw(canvas)
        canvas.restore()
        y += layout.height + 52f

        val ayahText = activity.getString(R.string.share_verse_ayah, TimeFormat.arabic(ayah))
        canvas.drawText(
            ayahText, (WIDTH - footPaint.measureText(ayahText)) / 2f,
            y - footPaint.fontMetrics.ascent, footPaint
        )
        y += footHeight + 14f

        val app = activity.getString(R.string.app_name)
        canvas.drawText(
            app, (WIDTH - footPaint.measureText(app)) / 2f,
            y - footPaint.fontMetrics.ascent, footPaint
        )
        return bitmap
    }
}
