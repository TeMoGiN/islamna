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

    private class Door(val title: Int, val sub: Int, val open: (AdhkarSectionsActivity) -> Unit)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_adhkar_sections)
        BottomNav.attach(this, BottomNav.ADHKAR)

        val list = findViewById<LinearLayout>(R.id.listAdhkarSections)
        val doors = doors()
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
        // An odd count leaves the last tile at half width with an empty half beside it,
        // so the grid keeps one rhythm instead of one wide tile at the end.
        if (doors.size % 2 == 1) {
            row?.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        }
    }

    private fun doors(): List<Door> = listOf(
        Door(R.string.morning_adhkar, R.string.sec_morning_sub) { it.open(Adhkar.KIND_MORNING) },
        Door(R.string.evening_adhkar, R.string.sec_evening_sub) { it.open(Adhkar.KIND_EVENING) },
        Door(R.string.after_prayer_adhkar, R.string.sec_after_prayer_sub) {
            it.open(Adhkar.KIND_AFTER_PRAYER)
        },
        Door(R.string.waking_adhkar, R.string.sec_waking_sub) { it.open(Adhkar.KIND_WAKING) },
        Door(R.string.sleep_adhkar, R.string.sec_sleep_sub) { it.open(Adhkar.KIND_SLEEP) },
        Door(R.string.jawami_adhkar, R.string.sec_jawami_sub) { it.open(Adhkar.KIND_JAWAMI) },
        Door(R.string.prophetic_adhkar, R.string.sec_prophetic_sub) { it.open(Adhkar.KIND_PROPHETIC) },
        Door(R.string.ruqyah_title, R.string.sec_ruqyah_sub) { it.startActivity(Intent(it, RuqyahActivity::class.java)) },
        Door(R.string.custom_adhkar, R.string.custom_adhkar_sub) {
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
