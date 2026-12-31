package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import com.google.android.material.button.MaterialButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** الورد اليومي: what he set, what he read today, and how many days in a row. */
class WirdActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_wird)

        val targets = listOf(
            R.id.btnWird1 to 1,
            R.id.btnWird2 to 2,
            R.id.btnWird5 to 5,
            R.id.btnWird10 to 10,
            R.id.btnWirdJuz to Wird.PAGES_PER_JUZ
        )
        for ((id, pages) in targets) {
            findViewById<MaterialButton>(id).setOnClickListener {
                // Tapping the target he already has turns the wird off, so the
                // setting is never a trap.
                Wird.setTarget(this, if (Wird.target(this) == pages) Wird.TARGET_OFF else pages)
                refresh()
            }
        }
        // Any number of pages he wants, not only the quick choices.
        val field = findViewById<android.widget.EditText>(R.id.etWirdTarget)
        val save = findViewById<View>(R.id.btnWirdSave)
        val applyField = {
            val pages = field.text.toString().trim().toIntOrNull()
            if (pages == null || pages < 1 || pages > 604) {
                android.widget.Toast.makeText(
                    this, getString(R.string.wird_field_bad), android.widget.Toast.LENGTH_SHORT
                ).show()
            } else {
                Wird.setTarget(this, pages)
                field.text?.clear()
                field.clearFocus()
                refresh()
            }
        }
        save.setOnClickListener { applyField() }
        field.setOnEditorActionListener { _, _, _ -> applyField(); true }

        findViewById<View>(R.id.btnWirdRead).setOnClickListener {
            startActivity(Intent(this, MushafActivity::class.java))
            finish()
        }
        refresh()
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
        refresh()
    }

    private fun refresh() {
        val status = Wird.status(this)
        val count = findViewById<TextView>(R.id.tvWirdCount)
        val streak = findViewById<TextView>(R.id.tvWirdStreak)
        val bar = findViewById<ProgressBar>(R.id.prWird)
        val next = findViewById<TextView>(R.id.tvWirdNext)
        val month = findViewById<TextView>(R.id.tvWirdMonth)

        findViewById<android.widget.EditText>(R.id.etWirdTarget).hint =
            getString(R.string.wird_field_hint)

        if (status.target == Wird.TARGET_OFF) {
            count.text = getString(R.string.wird_off)
            next.text = getString(R.string.wird_off)
        } else {
            count.text = getString(
                R.string.wird_count_today,
                TimeFormat.arabic(status.read),
                TimeFormat.arabic(status.target)
            )
            next.text =
                if (status.doneToday) getString(R.string.wird_done)
                else getString(R.string.wird_next_page, TimeFormat.arabic(status.read + 1))
        }
        pagesRow(status)

        // الختمة: the month's goal and how much of it he has read, from Khatma's own
        // record of the pages he opened. Nothing here is typed by hand.
        val khatma = Khatma.state(this)
        val goal = if (khatma.isSet) khatma.monthGoal else Khatma.PAGES_PER_KHATMA
        month.text = getString(
            R.string.wird_month_line,
            TimeFormat.arabic(goal),
            TimeFormat.arabic(khatma.read)
        )
        bar.max = goal.coerceAtLeast(1)
        bar.progress = khatma.read.coerceAtMost(goal)

        streak.text = when {
            status.doneToday && status.streak > 1 ->
                getString(R.string.wird_done_streak, TimeFormat.arabic(status.streak))
            status.doneToday -> getString(R.string.wird_done)
            status.streak > 1 -> getString(R.string.wird_streak, TimeFormat.arabic(status.streak))
            else -> getString(R.string.wird_streak_none)
        }
        for ((id, pages) in listOf(
            R.id.btnWird1 to 1, R.id.btnWird2 to 2, R.id.btnWird5 to 5,
            R.id.btnWird10 to 10, R.id.btnWirdJuz to Wird.PAGES_PER_JUZ
        )) {
            val button = findViewById<MaterialButton>(id)
            val chosen = status.target == pages
            button.isSelected = chosen
            button.backgroundTintList = null
            button.setBackgroundResource(
                if (chosen) R.drawable.bg_wird_chip_selected else R.drawable.bg_wird_chip
            )
            button.alpha = 1f
            button.setTextColor(
                if (chosen) getColor(R.color.tezhip_paper) else getColor(R.color.tezhip_ink)
            )
        }
    }

    /** The pages of today's wird, one pill each, the read ones filled. */
    private fun pagesRow(status: Wird.Status) {
        val row = findViewById<android.widget.LinearLayout>(R.id.rowWirdPages)
        row.removeAllViews()
        val target = if (status.target == Wird.TARGET_OFF) 0 else status.target
        val shown = target.coerceAtMost(20)
        val d = resources.displayMetrics.density
        val side = (30 * d).toInt()
        for (i in 1..shown) {
            val pill = TextView(this)
            pill.text = TimeFormat.arabic(i)
            pill.gravity = android.view.Gravity.CENTER
            pill.textSize = 12f
            pill.setTextColor(
                getColor(if (i <= status.read) R.color.tezhip_paper else R.color.tezhip_ink)
            )
            pill.setBackgroundResource(
                if (i <= status.read) R.drawable.bg_pill_on else R.drawable.bg_pill_off
            )
            val lp = android.widget.LinearLayout.LayoutParams(side, side)
            lp.marginEnd = (6 * d).toInt()
            row.addView(pill, lp)
        }
        if (target > shown) {
            val more = TextView(this)
            more.text = "…"
            more.setTextColor(getColor(R.color.tezhip_gold_deep))
            more.textSize = 12f
            row.addView(more)
        }
    }
}
