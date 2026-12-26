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

        findViewById<android.widget.EditText>(R.id.etWirdTarget).hint =
            getString(R.string.wird_field_hint)
        if (status.target == Wird.TARGET_OFF) {
            count.text = getString(R.string.wird_off)
            bar.max = 1
            bar.progress = 0
        } else {
            count.text = getString(
                R.string.wird_count,
                TimeFormat.arabic(status.read),
                TimeFormat.arabic(status.target)
            )
            bar.max = status.target
            bar.progress = status.read.coerceAtMost(status.target)
        }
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
            // The boxes sit on the page, not on a green panel: an unchosen one is the
            // page's own cream inside the frame's gold line, and only the chosen one
            // takes the green. Its number is dark ink on cream either way, so it stays
            // readable at a glance.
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
}
