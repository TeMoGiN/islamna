package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * الأذكار: a door for every set, and nothing mixed. The tab opens here so he picks the
 * set he wants; each door opens the same reading screen with its own counter, so nothing
 * new has to be learned.
 */
class AdhkarSectionsActivity : SimpleBase() {

    private class Door(
        val title: Int,
        val sub: Int,
        val kind: String?,
        val open: (AdhkarSectionsActivity) -> Unit
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_adhkar_sections)
        BottomNav.attach(this, BottomNav.ADHKAR)

        val list = findViewById<LinearLayout>(R.id.listAdhkarSections)
        val doors = doors()
        // The approved screen is one door per row, full width, in the order he reads
        // them: morning, evening, sleep, after the prayer, waking, then the rest.
        doors.forEach { door ->
            val tile = LayoutInflater.from(this).inflate(R.layout.row_section_tile, list, false)
            tile.findViewById<TextView>(R.id.tileTitle).setText(door.title)
            // «٢٥ ذكرًا · بعد الفجر»: the count is the app's own adhkar file, read the
            // same way the reading screen reads it, so the door never promises a number
            // the section does not hold.
            val count = door.kind?.let { Adhkar.set(this, it).size } ?: 0
            tile.findViewById<TextView>(R.id.tileSub).text =
                if (count > 0) getString(
                    R.string.sec_count_sub,
                    adhkarCount(count),
                    getString(door.sub)
                ) else getString(door.sub)
            tile.setOnClickListener { door.open(this) }
            list.addView(
                tile,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            )
        }
    }

    /** «٢٥ ذكرًا» for the count the section actually holds. */
    private fun adhkarCount(n: Int): String {
        val word = if (n in 3..10) "أذكار" else "ذكرًا"
        return TimeFormat.arabic(n) + " " + word
    }

    private fun doors(): List<Door> = listOf(
        Door(R.string.morning_adhkar, R.string.sec_morning_sub, Adhkar.KIND_MORNING) { it.open(Adhkar.KIND_MORNING) },
        Door(R.string.evening_adhkar, R.string.sec_evening_sub, Adhkar.KIND_EVENING) { it.open(Adhkar.KIND_EVENING) },
        Door(R.string.sleep_adhkar, R.string.sec_sleep_sub, Adhkar.KIND_SLEEP) { it.open(Adhkar.KIND_SLEEP) },
        Door(R.string.after_prayer_adhkar, R.string.sec_after_prayer_sub, Adhkar.KIND_AFTER_PRAYER) {
            it.open(Adhkar.KIND_AFTER_PRAYER)
        },
        Door(R.string.waking_adhkar, R.string.sec_waking_sub, Adhkar.KIND_WAKING) { it.open(Adhkar.KIND_WAKING) },
        Door(R.string.jawami_adhkar, R.string.sec_jawami_sub, Adhkar.KIND_JAWAMI) { it.open(Adhkar.KIND_JAWAMI) },
        Door(R.string.ruqyah_title, R.string.sec_ruqyah_sub, Adhkar.KIND_RUQYAH) { it.startActivity(Intent(it, RuqyahActivity::class.java)) },
        Door(R.string.prophetic_adhkar, R.string.sec_prophetic_sub, Adhkar.KIND_PROPHETIC) { it.open(Adhkar.KIND_PROPHETIC) },
        Door(R.string.custom_adhkar, R.string.custom_adhkar_sub, Adhkar.KIND_CUSTOM) {
            it.startActivity(Intent(it, CustomAdhkarActivity::class.java))
        }
    )

    private fun open(kind: String) {
        startActivity(
            Intent(this, AdhkarActivity::class.java)
                .putExtra(AdhkarActivity.EXTRA_KIND, kind)
        )
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
