package com.temoogin.nadi

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * خطة الحفظ: السورة والقدر اليومي، وورد اليوم مقسوم نصّين — جديد ومستحق مراجعته.
 * الحفظ والمراجعة بينزلوا على سلم التكرار المتباعد (١، ٣، ٧، ١٤، ٣٠ يومًا).
 */
class MemoriseActivity : SimpleBase() {

    private lateinit var prefs: Prefs
    private lateinit var column: LinearLayout
    private var draftSurah = 0
    private var draftPerDay = 5

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_memorise)
        prefs = Prefs(this)
        column = findViewById(R.id.colMemorise)
        build()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setBackgroundResource(R.drawable.bg_tezhip_card)
        val pad = dp(14)
        c.setPadding(pad, pad, pad, pad)
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.bottomMargin = dp(10)
        c.layoutParams = lp
        column.addView(c)
        return c
    }

    private fun label(parent: LinearLayout, text: String, size: Float, colour: Int, bold: Boolean = true): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = size
        if (bold) tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
        tv.setTextColor(colour)
        parent.addView(tv)
        return tv
    }

    private fun button(parent: LinearLayout, text: String, onTap: () -> Unit): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 15f
        tv.gravity = Gravity.CENTER
        tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
        tv.setTextColor(Accent.color(this, R.attr.nadiOnAccent))
        tv.setBackgroundResource(R.drawable.bg_pill_on)
        tv.setPadding(0, dp(13), 0, dp(13))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(10)
        tv.layoutParams = lp
        tv.setOnClickListener { onTap() }
        parent.addView(tv)
        return tv
    }

    private fun build() {
        column.removeAllViews()
        val plan = Memorise.plan(this)
        if (plan == null) {
            setup()
            return
        }
        val surahName = Quran.index(this).firstOrNull { it.number == plan.surah }?.name ?: ""
        val total = plan.to - plan.from + 1
        val done = Memorise.progress(this, plan)

        val head = card()
        label(head, surahName, 19f, getColor(R.color.tezhip_ink))
        label(
            head,
            getString(
                R.string.memorise_progress,
                TimeFormat.arabic(done), TimeFormat.arabic(total),
                TimeFormat.arabic(Memorise.streak(this))
            ),
            13.5f, getColor(R.color.nadi_text_secondary)
        )
        val late = Memorise.daysLate(this, plan)
        if (late > 0) {
            label(
                head,
                getString(R.string.memorise_late, TimeFormat.arabic(late)),
                13f, getColor(R.color.tezhip_gold_deep)
            )
        }

        val portion = Memorise.portion(this, plan)
        val due = Memorise.due(this, plan)

        val newCard = card()
        label(newCard, getString(R.string.memorise_new), 15f, getColor(R.color.tezhip_gold_deep))
        if (portion.isEmpty()) {
            label(newCard, getString(R.string.memorise_all_done), 14f, getColor(R.color.nadi_text_secondary))
        } else {
            label(
                newCard,
                getString(R.string.memorise_new_range, TimeFormat.arabic(portion.first()), TimeFormat.arabic(portion.last())),
                13.5f, getColor(R.color.nadi_text_secondary)
            )
            val ayahs = Quran.ayahs(this, plan.surah) ?: emptyList()
            val preview = portion.take(2).joinToString("\n") { a ->
                ayahs.getOrNull(a - 1)?.take(90) ?: ""
            }
            label(newCard, preview, 15f, getColor(R.color.tezhip_ink))
            button(newCard, getString(R.string.memorise_done_new)) {
                Memorise.markDone(this, portion)
                MemoriseAlarm.schedule(this)
                build()
            }
            button(newCard, getString(R.string.memorise_open_mushaf)) {
                startActivity(
                    android.content.Intent(this, MushafActivity::class.java)
                        .putExtra(MushafActivity.EXTRA_PAGE, Mushaf.pageOf(this, plan.surah, portion.first()))
                )
            }
        }

        val revCard = card()
        label(revCard, getString(R.string.memorise_review), 15f, getColor(R.color.tezhip_gold_deep))
        if (due.isEmpty()) {
            label(revCard, getString(R.string.memorise_no_review), 14f, getColor(R.color.nadi_text_secondary))
        } else {
            label(
                revCard,
                getString(R.string.memorise_due_count, TimeFormat.arabic(due.size)),
                13.5f, getColor(R.color.nadi_text_secondary)
            )
            // المراجعة بنص الآية نفسها، مش أرقام بس: الحافظ بيعرف من النص.
            val ayahs = Quran.ayahs(this, plan.surah) ?: emptyList()
            for (a in due.take(5)) {
                val line = TextView(this)
                line.text = getString(
                    R.string.memorise_ayah_line,
                    TimeFormat.arabic(a),
                    ayahs.getOrNull(a - 1)?.take(120) ?: ""
                )
                line.textSize = 15f
                line.setTypeface(line.typeface, android.graphics.Typeface.BOLD)
                line.setTextColor(getColor(R.color.tezhip_ink))
                line.setPadding(0, dp(6), 0, 0)
                revCard.addView(line)
            }
            if (due.size > 5) {
                label(
                    revCard,
                    getString(R.string.memorise_due_more, TimeFormat.arabic(due.size - 5)),
                    12.5f, getColor(R.color.nadi_text_secondary)
                )
            }
            button(revCard, getString(R.string.memorise_done_review)) {
                Memorise.markReviewed(this, due)
                build()
            }
        }

        val settings = card()
        label(
            settings,
            getString(
                R.string.memorise_reminder_line,
                TimeFormat.clock(plan.hour + plan.minute / 60.0, prefs.hour24()),
                getString(if (plan.remind) R.string.prayer_settings_on else R.string.prayer_settings_off)
            ),
            14f, getColor(R.color.tezhip_ink)
        )
        val remindLine = label(settings, getString(R.string.memorise_toggle_reminder), 13f, Accent.color(this))
        remindLine.setPadding(0, dp(10), 0, 0)
        remindLine.setOnClickListener {
            Memorise.savePlan(this, plan.copy(remind = !plan.remind))
            MemoriseAlarm.schedule(this)
            build()
        }
        val changeLine = label(settings, getString(R.string.memorise_change_plan), 13f, Accent.color(this))
        changeLine.setPadding(0, dp(10), 0, 0)
        changeLine.setOnClickListener { changePlan(plan) }
    }

    private fun changePlan(plan: Memorise.Plan) {
        val options = intArrayOf(3, 5, 10, -1)
        val labels = listOf(
            getString(R.string.memorise_per_day_n, TimeFormat.arabic(3)),
            getString(R.string.memorise_per_day_n, TimeFormat.arabic(5)),
            getString(R.string.memorise_per_day_n, TimeFormat.arabic(10)),
            getString(R.string.memorise_per_day_quarter)
        )
        val current = options.indexOf(plan.perDay).let { if (it < 0) 1 else it }
        SettingsDialogs.choose(this, R.string.memorise_per_day_title, labels, current) { picked ->
            Memorise.savePlan(this, plan.copy(perDay = options[picked]))
            build()
        }
    }

    private fun setup() {
        if (draftSurah == 0) draftSurah = 1
        val head = card()
        label(head, getString(R.string.memorise_setup_title), 16f, getColor(R.color.tezhip_ink))
        label(head, getString(R.string.memorise_setup_body), 13.5f, getColor(R.color.nadi_text_secondary))

        val index = Quran.index(this)
        val name = index.firstOrNull { it.number == draftSurah }?.name ?: ""
        val surahLine = label(
            head,
            getString(R.string.memorise_surah_line, name),
            15f, Accent.color(this)
        )
        surahLine.setPadding(0, dp(12), 0, 0)
        surahLine.setOnClickListener {
            val names = index.map { it.number to it.name }
            SettingsDialogs.choose(this, R.string.memorise_pick_surah, names.map { it.second }, draftSurah - 1) { picked ->
                draftSurah = names[picked].first
                build()
            }
        }
        val perDayLine = label(
            head,
            getString(
                R.string.memorise_per_day_line,
                if (draftPerDay > 0) getString(R.string.memorise_per_day_n, TimeFormat.arabic(draftPerDay))
                else getString(R.string.memorise_per_day_quarter)
            ),
            15f, Accent.color(this)
        )
        perDayLine.setPadding(0, dp(12), 0, 0)
        perDayLine.setOnClickListener {
            val options = intArrayOf(3, 5, 10, -1)
            val labels = listOf(
                getString(R.string.memorise_per_day_n, TimeFormat.arabic(3)),
                getString(R.string.memorise_per_day_n, TimeFormat.arabic(5)),
                getString(R.string.memorise_per_day_n, TimeFormat.arabic(10)),
                getString(R.string.memorise_per_day_quarter)
            )
            val current = options.indexOf(draftPerDay).let { if (it < 0) 1 else it }
            SettingsDialogs.choose(this, R.string.memorise_per_day_title, labels, current) { picked ->
                draftPerDay = options[picked]
                build()
            }
        }
        button(head, getString(R.string.memorise_start)) {
            val count = index.firstOrNull { it.number == draftSurah }?.ayahCount ?: 1
            Memorise.savePlan(
                this,
                Memorise.Plan(
                    surah = draftSurah, from = 1, to = count,
                    perDay = draftPerDay, hour = 20, minute = 0, remind = true
                )
            )
            MemoriseAlarm.schedule(this)
            build()
        }
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
