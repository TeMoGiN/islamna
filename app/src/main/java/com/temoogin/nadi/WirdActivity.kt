package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

/** الورد اليومي: what he set, what he read today, and how many days in a row. */
class WirdActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_wird)
        styleBand()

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

    /** The drawn band keeps its proportions and its title fits inside it. */
    private fun styleBand() {
        val box = findViewById<View>(R.id.boxWirdBand)
        val title = findViewById<TextView>(R.id.tvWirdTitle)
        box.post {
            val width = (box.parent as? View)?.width ?: box.width
            if (width <= 0) return@post
            val params = box.layoutParams
            params.height = (width * 0.15f).toInt()
            box.layoutParams = params
            val probe = android.text.TextPaint(title.paint)
            var size = width * 0.052f
            val maxWidth = width * 0.72f
            while (size > 8f) {
                probe.textSize = size
                if (probe.measureText(title.text.toString()) <= maxWidth) break
                size -= 0.5f
            }
            title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size)
        }
    }

    override fun onResume() {
        super.onResume()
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
            button.isSelected = status.target == pages
            button.alpha = if (status.target == pages) 1f else 0.62f
            button.setTextColor(
                if (status.target == pages) getColor(R.color.nadi_accent_dark)
                else getColor(R.color.tezhip_ink)
            )
        }
    }
}
