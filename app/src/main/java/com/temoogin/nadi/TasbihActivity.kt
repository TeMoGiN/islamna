package com.temoogin.nadi

import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * المسبحة: a free counter, separate from the adhkar cards, with the three goals people
 * actually use — 28, 33 and 100. The count is kept on the device only, and a new day
 * starts the day's total again without touching the running count.
 */
class TasbihActivity : SimpleBase() {

    private lateinit var sp: android.content.SharedPreferences
    private lateinit var tvCount: TextView
    private lateinit var tvGoal: TextView
    private lateinit var tvToday: TextView
    private lateinit var tvHint: TextView
    private lateinit var chips: List<MaterialButton>

    private var count = 0
    private var goal = 33
    private var todayCount = 0
    private var announced = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_tasbih)
        sp = getSharedPreferences(SP, MODE_PRIVATE)

        tvCount = findViewById(R.id.tvCount)
        tvGoal = findViewById(R.id.tvGoal)
        tvToday = findViewById(R.id.tvToday)
        tvHint = findViewById(R.id.tvHint)
        chips = listOf(
            findViewById<MaterialButton>(R.id.chip28),
            findViewById<MaterialButton>(R.id.chip33),
            findViewById<MaterialButton>(R.id.chip100)
        )

        goal = sp.getInt(KEY_GOAL, 33)
        count = sp.getInt(KEY_COUNT, 0)
        rollDay()

        findViewById<View>(R.id.ringTap).setOnClickListener { tap() }
        findViewById<MaterialButton>(R.id.btnReset).setOnClickListener {
            count = 0
            announced = false
            sp.edit().putInt(KEY_COUNT, 0).apply()
            render()
        }
        chips[0].tag = 28
        chips[1].tag = 33
        chips[2].tag = 100
        chips[0].setOnClickListener { setGoal(28) }
        chips[1].setOnClickListener { setGoal(33) }
        chips[2].setOnClickListener { setGoal(100) }

        render()
    }

    /** A new calendar day empties the day's total, not the counter he is using. */
    private fun rollDay() {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val saved = sp.getString(KEY_DAY, "")
        if (saved != day) {
            todayCount = 0
            sp.edit().putString(KEY_DAY, day).putInt(KEY_TODAY, 0).apply()
        } else {
            todayCount = sp.getInt(KEY_TODAY, 0)
        }
    }

    private fun tap() {
        count++
        todayCount++
        sp.edit().putInt(KEY_COUNT, count).putInt(KEY_TODAY, todayCount).apply()
        val reached = !announced && count >= goal
        if (reached) announced = true
        pulse()
        render()
        if (reached) tvHint.text = getString(R.string.tasbih_done)
    }

    private fun setGoal(value: Int) {
        goal = value
        announced = count >= goal
        sp.edit().putInt(KEY_GOAL, goal).apply()
        render()
    }

    /** The face gives under the finger: no sound, no vibration, no permission. */
    private fun pulse() {
        val face = findViewById<View>(R.id.ringTap)
        face.animate().scaleX(0.965f).scaleY(0.965f).setDuration(70).withEndAction {
            face.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
        }.start()
    }

    private fun render() {
        // Arabic-Indic zero is a dot: an untouched counter would show an empty ring,
        // so the face asks for the first tap and the number takes over from there.
        if (count == 0) {
            tvCount.text = getString(R.string.tasbih_start)
            tvCount.textSize = 19f
            // The prompt is a label, not the count: it takes the secondary ink so a
            // themed accent never repaints it, and the number keeps its own green.
            tvCount.setTextColor(getColor(R.color.nadi_text_secondary))
        } else {
            tvCount.text = arabic(count)
            tvCount.textSize = 72f
            tvCount.setTextColor(getColor(R.color.tasbih_count))
        }
        tvGoal.text = getString(R.string.tasbih_of, arabic(goal))
        tvToday.text = getString(R.string.tasbih_today, arabic(todayCount))
        tvHint.text = getString(if (count >= goal) R.string.tasbih_done else R.string.tasbih_hint)
        for (chip in chips) {
            val on = (chip.tag as Int) == goal
            // Fixed pairs, not theme tokens: the same green and gold in day and night,
            // so the chip labels never flip to an unreadable colour.
            chip.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                    if (on) Accent.color(this, R.attr.nadiAccentFill) else getColor(R.color.tasbih_chip_off_bg)
                )
            )
            chip.setTextColor(if (on) Accent.color(this, R.attr.nadiOnAccent) else getColor(R.color.tasbih_chip_off_text))
        }
    }

    private fun arabic(n: Int): String {
        val sb = StringBuilder()
        for (c in n.toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    private companion object {
        const val SP = "tasbih"
        const val KEY_COUNT = "count"
        const val KEY_GOAL = "goal"
        const val KEY_TODAY = "today"
        const val KEY_DAY = "day"
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
