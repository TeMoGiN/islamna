package com.temoogin.nadi

import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

/**
 * الختمات: the monthly target in khatmas, what it means per day, the juz covered so
 * far, and the record of the finished ones.
 *
 * Nothing here is ticked by hand. The pages come from the mushaf reader, and the
 * day's share is always what is left divided by the days left, so a short day is
 * absorbed by the rest of the month without anyone doing arithmetic.
 */
class KhatmaActivity : AppCompatActivity() {

    private lateinit var grid: LinearLayout
    private lateinit var logList: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_khatma)
        grid = findViewById(R.id.gridKhatmaJuz)
        logList = findViewById(R.id.listKhatmaLog)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
        refresh()
    }

    private fun refresh() {
        val state = Khatma.state(this)
        buildTargets(state)
        // With no target there is nothing honest to show for the share, the pages left,
        // the pace or the juz, so the screen asks for a number instead of inventing one.
        val figures = if (state.isSet) android.view.View.VISIBLE else android.view.View.GONE
        findViewById<android.view.View>(R.id.cardKhatmaFigures).visibility = figures
        findViewById<android.view.View>(R.id.cardKhatmaJuz).visibility = figures
        findViewById<android.widget.TextView>(R.id.tvKhatmaUnset).visibility =
            if (state.isSet) android.view.View.GONE else android.view.View.VISIBLE
        if (!state.isSet) {
            buildGrid(state)
            buildLog(state)
            return
        }
        findViewById<TextView>(R.id.tvKhatmaTodayNeed).text =
            getString(R.string.khatma_today_need, number(state.perDay))
        findViewById<TextView>(R.id.tvKhatmaTodayDone).text =
            getString(R.string.khatma_read_so_far, number(state.read), number(state.monthGoal))
        // A finished khatma is worth naming; zero is not.
        findViewById<TextView>(R.id.tvKhatmaMonthDone).text =
            if (state.khatmasDone == 0) {
                getString(R.string.khatma_month_done_juz_only, number(state.juzDone))
            } else {
                getString(
                    R.string.khatma_month_done,
                    number(state.juzDone), number(state.khatmasDone)
                )
            }
        findViewById<TextView>(R.id.tvKhatmaRemaining).text =
            getString(R.string.khatma_remaining, number(state.remaining), number(state.daysLeft))
        val pace = findViewById<TextView>(R.id.tvKhatmaPace)
        val ahead = state.ahead
        pace.text = when {
            ahead >= 1 -> getString(R.string.khatma_ahead, number(ahead))
            ahead <= -1 -> getString(R.string.khatma_behind, number(-ahead))
            else -> getString(R.string.khatma_onpace)
        }
        pace.setTextColor(
            if (ahead < -1) getColor(R.color.tezhip_gold_deep) else Accent.color(this)
        )
        buildGrid(state)
        buildLog(state)
    }

    private fun buildTargets(state: Khatma.State) {
        val field = findViewById<android.widget.EditText>(R.id.etKhatmaTarget)
        field.hint = if (state.isSet) {
            getString(R.string.khatma_target_field_hint, number(state.target))
        } else {
            getString(R.string.khatma_target_field_hint_empty)
        }
        findViewById<com.google.android.material.button.MaterialButton>(R.id.btnKhatmaTargetSave)
            .setOnClickListener {
                val typed = field.text.toString().trim().toIntOrNull()
                if (typed == null || typed < 1 || typed > 99) {
                    android.widget.Toast.makeText(
                        this, getString(R.string.khatma_target_bad), android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Khatma.setTarget(this, typed)
                    field.text?.clear()
                    field.clearFocus()
                    refresh()
                }
            }
        // Clearing the target is a first-class choice, not a hidden gesture.
        findViewById<com.google.android.material.button.MaterialButton>(R.id.btnKhatmaTargetClear)
            .visibility = if (state.isSet) android.view.View.VISIBLE else android.view.View.GONE
        findViewById<com.google.android.material.button.MaterialButton>(R.id.btnKhatmaTargetClear)
            .setOnClickListener {
                Khatma.setTarget(this, 0)
                field.text?.clear()
                field.clearFocus()
                refresh()
            }
        val row = findViewById<LinearLayout>(R.id.rowKhatmaTargets)
        row.removeAllViews()
        for (n in 1..4) {
            val chip = MaterialButton(this).apply {
                text = getString(R.string.khatma_target_chip, number(n))
                textSize = 15f
                isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(6) }
                if (n == state.target) {
                    setBackgroundColor(ContextCompat.getColor(context, R.color.tezhip_panel))
                }
                setOnClickListener {
                    Khatma.setTarget(this@KhatmaActivity, n)
                    refresh()
                }
            }
            row.addView(chip)
        }
    }

    /** The thirty juz of the khatma, filled as the pages he reads cover them. */
    private fun buildGrid(state: Khatma.State) {
        grid.removeAllViews()
        var juz = 1
        for (rowIndex in 0 until 6) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            for (col in 0 until 5) {
                val n = juz
                val done = state.read >= n * Khatma.PAGES_PER_JUZ
                val partial = !done && state.read > (n - 1) * Khatma.PAGES_PER_JUZ
                row.addView(TextView(this).apply {
                    text = number(n)
                    gravity = Gravity.CENTER
                    textSize = 15f
                    layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                        setMargins(dp(3), dp(3), dp(3), dp(3))
                    }
                    setBackgroundResource(
                        when {
                            done -> R.drawable.bg_khatma_juz_done
                            partial -> R.drawable.bg_khatma_juz_part
                            else -> R.drawable.bg_khatma_juz
                        }
                    )
                    setTextColor(
                        ContextCompat.getColor(
                            context, if (done) R.color.tezhip_ink_on_panel else R.color.tezhip_ink
                        )
                    )
                })
                juz++
            }
            grid.addView(row)
        }
    }

    private fun buildLog(state: Khatma.State) {
        logList.removeAllViews()
        if (state.log.isEmpty()) {
            logList.addView(TextView(this).apply {
                text = getString(R.string.khatma_log_empty)
                textSize = 14f
                setTextColor(ContextCompat.getColor(context, R.color.tezhip_gold_deep))
            })
            return
        }
        state.log.reversed().forEach { date ->
            logList.addView(TextView(this).apply {
                text = getString(R.string.khatma_log_item, prettyDate(date))
                textSize = 15f
                setPadding(0, dp(4), 0, dp(4))
                setTextColor(ContextCompat.getColor(context, R.color.tezhip_ink))
            })
        }
    }

    /** 2026-12-13 -> ١٣ ديسمبر ٢٠٢٦ */
    private fun prettyDate(iso: String): String {
        val parts = iso.split('-')
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return iso
        val month = parts.getOrNull(1)?.toIntOrNull() ?: return iso
        val day = parts.getOrNull(2)?.toIntOrNull() ?: return iso
        val names = resources.getStringArray(R.array.khatma_months)
        val monthName = names.getOrNull((month - 1).coerceIn(0, names.size - 1)) ?: ""
        return "%s %s %s".format(number(day), monthName, number(year))
    }

    private fun number(value: Int): String = TimeFormat.arabic(value)

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
