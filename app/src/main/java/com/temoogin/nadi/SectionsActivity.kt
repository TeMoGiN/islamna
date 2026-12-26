package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * الأقسام: the app's index. It replaces المزيد rather than sitting beside it, so every
 * screen has exactly one way in. The list is data: a group heading and its doors, each
 * door a title, one line about it, and where it goes.
 */
class SectionsActivity : SimpleBase() {

    private class Door(val title: Int, val sub: Int, val open: (SectionsActivity) -> Unit)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_sections)
        BottomNav.attach(this, BottomNav.SECTIONS)

        val list = findViewById<LinearLayout>(R.id.listSections)
        for ((heading, doors) in groups()) {
            list.addView(headingView(heading))
            var row: LinearLayout? = null
            doors.forEachIndexed { index, door ->
                if (index % 2 == 0) {
                    row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = dp(8) }
                    }
                    list.addView(row)
                }
                val tile = LayoutInflater.from(this).inflate(R.layout.row_section_tile, row, false)
                tile.findViewById<TextView>(R.id.tileTitle).setText(door.title)
                tile.findViewById<TextView>(R.id.tileSub).setText(door.sub)
                tile.setOnClickListener { door.open(this) }
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                if (index % 2 == 0) lp.marginEnd = dp(5) else lp.marginStart = dp(5)
                row?.addView(tile, lp)
            }
            // An odd group leaves its last door at half width with an empty half beside
            // it, so the grid keeps one rhythm instead of one wide tile at the end.
            if (doors.size % 2 == 1) {
                row?.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            }
        }
    }

    private fun headingView(text: Int): View {
        val tv = TextView(this)
        tv.setText(text)
        tv.setTextColor(getColor(R.color.tezhip_gold_deep))
        tv.textSize = 13.5f
        tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
        tv.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(16) }
        return tv
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun groups(): List<Pair<Int, List<Door>>> = listOf(
        R.string.sec_group_read to listOf(
            Door(R.string.sec_quran, R.string.sec_quran_sub) { it.open(QuranActivity::class.java) },
            Door(R.string.sec_mushaf, R.string.sec_mushaf_sub) { it.openMushaf() },
            Door(R.string.sec_favourites, R.string.sec_favourites_sub) {
                it.open(FavouritesActivity::class.java)
            },
            Door(R.string.sec_wird, R.string.sec_wird_sub) { it.open(WirdActivity::class.java) },
            Door(R.string.sec_khatma, R.string.sec_khatma_sub) { it.open(KhatmaActivity::class.java) },
            Door(R.string.sec_memorise, R.string.sec_memorise_sub) { it.open(MemoriseActivity::class.java) },
            Door(R.string.sec_topics, R.string.sec_topics_sub) { it.openStudy(StudyActivity.MODE_TOPICS) },
            Door(R.string.sec_tafsir, R.string.sec_tafsir_sub) {
                it.open(TafsirActivity::class.java)
            },
            Door(R.string.sec_nawawi, R.string.sec_nawawi_sub) {
                it.open(NawawiActivity::class.java)
            },
            Door(R.string.sec_listen, R.string.sec_listen_sub) { it.open(ListenActivity::class.java) },
            Door(R.string.sec_tajweed_lessons, R.string.sec_tajweed_lessons_sub) {
                it.open(TajweedLessonsActivity::class.java)
            },
        ),
        R.string.sec_group_dua to listOf(
            Door(R.string.sec_jawami, R.string.sec_jawami_sub) {
                it.openAdhkar(Adhkar.KIND_JAWAMI)
            },
            Door(R.string.sec_prophetic, R.string.sec_prophetic_sub) {
                it.openAdhkar(Adhkar.KIND_PROPHETIC)
            },
            Door(R.string.sec_ruqyah, R.string.sec_ruqyah_sub) { it.open(RuqyahActivity::class.java) },
            Door(R.string.sec_custom_adhkar, R.string.sec_custom_adhkar_sub) {
                it.open(CustomAdhkarActivity::class.java)
            },
            Door(R.string.sec_morning, R.string.sec_morning_sub) {
                it.openAdhkar(Adhkar.KIND_MORNING)
            },
            Door(R.string.sec_evening, R.string.sec_evening_sub) {
                it.openAdhkar(Adhkar.KIND_EVENING)
            },
            Door(R.string.sleep_adhkar, R.string.sec_sleep_sub) {
                it.openAdhkar(Adhkar.KIND_SLEEP)
            },
            Door(R.string.waking_adhkar, R.string.sec_waking_sub) {
                it.openAdhkar(Adhkar.KIND_WAKING)
            },
            Door(R.string.after_prayer_adhkar, R.string.sec_after_prayer_sub) {
                it.openAdhkar(Adhkar.KIND_AFTER_PRAYER)
            }
        ),
        R.string.sec_group_prayer to listOf(
            Door(R.string.sec_qibla, R.string.sec_qibla_sub) { it.open(QiblaActivity::class.java) },
            Door(R.string.sec_tasbih, R.string.sec_tasbih_sub) { it.open(TasbihActivity::class.java) },
            Door(R.string.sec_adhan, R.string.sec_adhan_sub) { it.open(AdhanSoundActivity::class.java) },
            Door(R.string.sec_hijri, R.string.sec_hijri_sub) { it.open(HijriCalendarActivity::class.java) },
            Door(R.string.sec_ramadan, R.string.sec_ramadan_sub) { it.open(RamadanActivity::class.java) }
        ),
        R.string.sec_group_app to listOf(
            Door(R.string.sec_settings, R.string.sec_settings_sub) { it.open(SettingsActivity::class.java) },
            Door(R.string.sec_fonts, R.string.sec_fonts_sub) { it.open(FontsActivity::class.java) },
            Door(R.string.sec_backup, R.string.sec_backup_sub) { it.open(BackupActivity::class.java) }
        )
    )

    private fun open(target: Class<*>) {
        startActivity(Intent(this, target))
    }

    /** المصحف opens where he left off, the same reference the home card uses. */
    private fun openMushaf() {
        // رواية ورش بتتقرأ سورة سورة: ترقيمها وصفحاتها مش صفحات مصحف حفص.
        if (Prefs(this).riwayah() == "warsh") {
            startActivity(Intent(this, WarshActivity::class.java))
            return
        }
        // Opening the mushaf is coming back to his reading, so it opens where he stopped.
        // His bookmark is a mark he set, not his place: opening on it moved his reading
        // place to the marked page every time, and the next open followed it there. The
        // mark is still one tap away in العلامات.
        startActivity(Intent(this, MushafActivity::class.java))
    }

    private fun openStudy(mode: String) {
        startActivity(
            Intent(this, StudyActivity::class.java).putExtra(StudyActivity.EXTRA_MODE, mode)
        )
    }

    private fun openAdhkar(kind: String) {
        startActivity(
            Intent(this, AdhkarActivity::class.java).putExtra(AdhkarActivity.EXTRA_KIND, kind)
        )
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
