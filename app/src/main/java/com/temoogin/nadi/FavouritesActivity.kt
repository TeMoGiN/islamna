package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * المفضلة: الآيات التي حفظها، كل واحدة بكرت فيه اسم السورة ورقم الآية وأول كلماتها،
 * والضغط عليها يفتح المصحف على صفحتها. وتُزال من هنا أو من قائمة الآية نفسها.
 */
class FavouritesActivity : SimpleBase() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_favourites)
        BottomNav.attach(this, BottomNav.QURAN)
        render()
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
        if (this::class.java == FavouritesActivity::class.java) render()
    }

    private fun render() {
        val list = findViewById<LinearLayout>(R.id.listFavourites)
        list.removeAllViews()

        val kept = Favourites.list(this)
        if (kept.isEmpty()) {
            val empty = TextView(this)
            empty.setText(R.string.favourite_empty)
            empty.textSize = 13f
            empty.setLineSpacing(dp(4).toFloat(), 1f)
            empty.setTextColor(getColor(R.color.nadi_text_secondary))
            empty.setPadding(dp(4), dp(12), dp(4), dp(12))
            list.addView(empty)
            return
        }

        val index = Quran.index(this)
        for ((surah, ayah) in kept) {
            val info = index.firstOrNull { it.number == surah }
            val text = Quran.ayahs(this, surah)?.getOrNull(ayah - 1).orEmpty()

            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.setBackgroundResource(R.drawable.bg_tezhip_card)
            card.setPadding(dp(16), dp(14), dp(16), dp(12))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = dp(10)
            card.layoutParams = params

            val head = LinearLayout(this)
            head.orientation = LinearLayout.HORIZONTAL
            head.gravity = Gravity.CENTER_VERTICAL

            val title = TextView(this)
            title.text = getString(R.string.favourite_title, info?.name ?: "", TimeFormat.arabic(ayah))
            title.textSize = 13.5f
            title.setTypeface(title.typeface, android.graphics.Typeface.BOLD)
            title.setTextColor(getColor(R.color.tezhip_gold_deep))
            head.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            val remove = TextView(this)
            remove.setText(R.string.favourite_remove)
            remove.textSize = 12.5f
            remove.setTypeface(remove.typeface, android.graphics.Typeface.BOLD)
            remove.setTextColor(Accent.color(this))
            remove.setPadding(dp(10), dp(4), dp(4), dp(4))
            remove.setOnClickListener {
                Favourites.remove(this, surah, ayah)
                render()
            }
            head.addView(remove)
            card.addView(head)

            val body = TextView(this)
            body.text = text
            body.textSize = 15f
            body.setLineSpacing(dp(5).toFloat(), 1f)
            body.maxLines = 3
            body.ellipsize = android.text.TextUtils.TruncateAt.END
            body.setTextColor(getColor(R.color.tezhip_ink))
            body.setPadding(0, dp(8), 0, 0)
            card.addView(body)

            card.setOnClickListener {
                startActivity(
                    Intent(this, MushafActivity::class.java)
                        .putExtra(MushafActivity.EXTRA_PAGE, Mushaf.pageOf(this, surah, ayah))
                )
            }
            list.addView(card)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
