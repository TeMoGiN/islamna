package com.temoogin.nadi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * الأربعون النووية: قائمة الأربعين، وبالضغط على حديث يفتح نصه وشرحه القصير.
 * نفس شكل شاشة المواضيع (activity_study) لأن الشكل واحد: عنوان، ملاحظة، قائمة كروت.
 */
class NawawiActivity : SimpleBase() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_study)
        BottomNav.attach(this, BottomNav.SECTIONS)

        val n = intent.getIntExtra(EXTRA_NUMBER, 0)
        if (n > 0) showHadith(n) else showList()
    }

    private fun showList() {
        findViewById<TextView>(R.id.tvStudyTitle).setText(R.string.nawawi_title)
        findViewById<TextView>(R.id.tvSampleNote).apply {
            text = getString(R.string.nawawi_note)
            visibility = View.VISIBLE
        }
        val list = findViewById<LinearLayout>(R.id.listStudy)
        list.removeAllViews()
        val items = Nawawi.items(this)
        if (items.isEmpty()) {
            list.addView(note(getString(R.string.study_empty)))
            return
        }
        for (item in items) {
            val card = card(arabic(item.n) + ". " + item.title, getString(R.string.nawawi_open))
            card.setOnClickListener {
                startActivity(
                    Intent(this, NawawiActivity::class.java).putExtra(EXTRA_NUMBER, item.n)
                )
            }
            list.addView(card)
        }
    }

    private fun showHadith(n: Int) {
        val item = Nawawi.byNumber(this, n)
        if (item == null) {
            showList()
            return
        }
        findViewById<TextView>(R.id.tvStudyTitle).text =
            getString(R.string.nawawi_ref, arabic(item.n), item.title)
        findViewById<TextView>(R.id.tvSampleNote).visibility = View.GONE
        val list = findViewById<LinearLayout>(R.id.listStudy)
        list.removeAllViews()

        list.addView(block(item.text, getString(R.string.nawawi_text_label), 19f))

        val sharhHead = TextView(this)
        sharhHead.text = getString(R.string.nawawi_sharh_label)
        sharhHead.textSize = 13f
        sharhHead.setTypeface(sharhHead.typeface, android.graphics.Typeface.BOLD)
        sharhHead.setTextColor(getColor(R.color.nadi_text_secondary))
        sharhHead.setPadding(0, dp(14), 0, 0)
        list.addView(sharhHead)
        list.addView(block(item.sharh, null, 17f))

        val back = note(getString(R.string.nawawi_back))
        back.isClickable = true
        back.setOnClickListener { finish() }
        list.addView(back)
    }

    private fun block(body: String, label: String?, size: Float): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setBackgroundResource(R.drawable.bg_section_tile)
        box.setPadding(dp(14), dp(12), dp(14), dp(12))
        if (label != null) {
            val head = TextView(this)
            head.text = label
            head.textSize = 11f
            head.setTextColor(getColor(R.color.nadi_text_secondary))
            head.setPadding(0, 0, 0, dp(6))
            box.addView(head)
        }
        val tv = TextView(this)
        tv.text = body
        tv.textSize = size
        tv.setLineSpacing(dp(6).toFloat(), 1f)
        tv.setTypeface(android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL))
        tv.setTextColor(getColor(R.color.tezhip_ink))
        box.addView(tv)
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(8)
        box.layoutParams = lp
        return box
    }

    private fun card(title: String, sub: String): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setBackgroundResource(R.drawable.bg_section_tile)
        box.setPadding(dp(14), dp(13), dp(14), dp(13))
        val head = TextView(this)
        head.text = title
        head.textSize = 16f
        head.setTypeface(head.typeface, android.graphics.Typeface.BOLD)
        head.setTextColor(getColor(R.color.tezhip_ink))
        val line = TextView(this)
        line.text = sub
        line.textSize = 11f
        line.setTextColor(getColor(R.color.nadi_text_secondary))
        line.setPadding(0, dp(3), 0, 0)
        box.addView(head)
        box.addView(line)
        box.isClickable = true
        box.isFocusable = true
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(8)
        box.layoutParams = lp
        return box
    }

    private fun note(text: String): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 15f
        tv.setTextColor(getColor(R.color.tezhip_ink))
        tv.setPadding(0, dp(10), 0, dp(6))
        return tv
    }

    private fun arabic(n: Int): String {
        val sb = StringBuilder()
        for (c in n.toString()) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        return sb.toString()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_NUMBER = "hadith_number"
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
