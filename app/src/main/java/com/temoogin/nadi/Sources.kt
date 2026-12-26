package com.temoogin.nadi

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/**
 * The sources section on the home screen: where every bundled text, sound and
 * font came from, what its licence or terms allow, and where to read it.
 *
 * It lives here, on the screen anyone passes before opening the mushaf, so the
 * Quran text's source stays clearly indicated and linked, as Tanzil's terms
 * require, without a line under the surahs.
 */
object Sources {

    private data class Entry(
        val title: String,
        val body: String,
        val terms: String? = null,
        val linkLabel: String? = null,
        val link: String? = null
    )

    fun fill(activity: Activity, column: LinearLayout) {
        val d = activity.resources.displayMetrics.density
        column.removeAllViews()
        for (entry in entries(activity)) {
            val card = LinearLayout(activity)
            card.orientation = LinearLayout.VERTICAL
            card.setBackgroundResource(R.drawable.bg_card)
            val pad = (15 * d).toInt()
            card.setPadding(pad, pad, pad, pad)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = (10 * d).toInt()
            card.layoutParams = params

            card.addView(line(activity, entry.title, 15.5f, R.color.nadi_accent_dark, true, 0f))

            val body = line(activity, entry.body, 13.5f, R.color.nadi_text, false, 1.5f)
            body.setPadding(0, (6 * d).toInt(), 0, 0)
            card.addView(body)

            if (entry.terms != null) {
                val terms = line(activity, entry.terms, 12f, R.color.nadi_text_secondary, false, 1.45f)
                terms.setPadding(0, (6 * d).toInt(), 0, 0)
                card.addView(terms)
            }

            if (entry.link != null) {
                val url = entry.link
                val link = line(activity, entry.linkLabel ?: url, 13f, R.color.nadi_accent, false, 1.3f)
                link.paintFlags = link.paintFlags or android.graphics.Paint.UNDERLINE_TEXT_FLAG
                link.setPadding(0, (9 * d).toInt(), 0, (2 * d).toInt())
                link.setOnClickListener {
                    try {
                        activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (t: Throwable) {
                        // No browser installed. The address is on screen either way.
                    }
                }
                card.addView(link)
            }

            column.addView(card)
        }
    }

    private fun line(
        activity: Activity, text: String, size: Float, colorRes: Int,
        bold: Boolean, spacing: Float
    ): TextView {
        val tv = TextView(activity)
        tv.text = text
        tv.textSize = size
        tv.gravity = Gravity.START
        tv.setTextColor(
            when (colorRes) {
                R.color.nadi_accent -> Accent.color(activity)
                R.color.nadi_accent_dark -> Accent.color(activity, R.attr.nadiAccentDeep)
                else -> activity.getColor(colorRes)
            }
        )
        if (bold) tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
        tv.setLineSpacing(0f, spacing)
        return tv
    }

    private fun entries(activity: Activity): List<Entry> = listOf(
        Entry(
            activity.getString(R.string.sources_rights_title),
            activity.getString(R.string.sources_rights_body)
        ),
        Entry(
            activity.getString(R.string.sources_tafsir_title),
            activity.getString(R.string.sources_tafsir_body),
            activity.getString(R.string.sources_tafsir_terms)
        ),
        Entry(
            activity.getString(R.string.sources_quran_title),
            activity.getString(R.string.sources_quran_body),
            activity.getString(R.string.sources_quran_terms),
            activity.getString(R.string.sources_link_tanzil),
            "https://tanzil.net"
        ),
        Entry(
            activity.getString(R.string.sources_cities_title),
            activity.getString(R.string.sources_cities_body),
            activity.getString(R.string.sources_cities_terms),
            activity.getString(R.string.sources_link_geonames),
            "https://www.geonames.org/"
        ),
        Entry(
            activity.getString(R.string.sources_adhkar_title),
            activity.getString(R.string.sources_adhkar_body),
            activity.getString(R.string.sources_adhkar_licence),
            activity.getString(R.string.sources_link_adhkar),
            "https://github.com/YousefAsalya/Islamic-Pro-azkar-API"
        ),
        Entry(
            activity.getString(R.string.sources_font_title),
            activity.getString(R.string.sources_font_body),
            activity.getString(R.string.sources_font_licence),
            activity.getString(R.string.sources_link_font),
            "https://github.com/silnrsi/font-scheherazade"
        ),
        Entry(
            activity.getString(R.string.sources_ornament_title),
            activity.getString(R.string.sources_ornament_body)
        ),
        Entry(
            activity.getString(R.string.sources_hadith_title),
            activity.getString(R.string.sources_hadith_body),
            null,
            activity.getString(R.string.sources_link_sunnah),
            "https://sunnah.com"
        ),
        Entry(
            activity.getString(R.string.sources_app_title),
            activity.getString(R.string.sources_app_body)
        )
    )
}
