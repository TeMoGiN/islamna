package com.temoogin.nadi

import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/**
 * تخصيص الرئيسية: كل كارت في الرئيسية بمفتاح إخفاء/إظهار، وسهمين لترتيبه.
 * كارت الصلاة ثابت في الأول: هو الشاشة نفسها.
 */
class HomeCustomiseActivity : SimpleBase() {

    private lateinit var prefs: Prefs
    private lateinit var column: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_home_customise)
        prefs = Prefs(this)
        column = findViewById(R.id.colCustomise)
        build()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun build() {
        column.removeAllViews()
        for (id in HomeLayout.order(prefs)) {
            val block = HomeLayout.BLOCKS.firstOrNull { it.id == id } ?: continue
            column.addView(blockCard(block))
        }
        column.addView(saveButton())
    }

    /** The card whose move is already queued for the next frame. */
    private var movePending: String? = null

    private fun blockCard(block: HomeLayout.Block): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        card.setBackgroundResource(R.drawable.bg_tezhip_card)
        val pad = dp(14)
        card.setPadding(pad, pad, pad, pad)
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.bottomMargin = dp(10)
        card.layoutParams = lp

        // المفتاح على الشمال زي الصورة، والعنوان وتحته وصفه في النص، ومقبض الترتيب على اليمين.
        if (block.canHide) {
            val holder = android.widget.FrameLayout(this)
            holder.isClickable = true
            val hp = LinearLayout.LayoutParams(dp(52), dp(44))
            hp.marginEnd = dp(6)
            holder.layoutParams = hp
            val sw = TasbihSwitch(this)
            sw.checked = !prefs.homeHidden(block.id)
            sw.accentColor = Accent.color(this)
            sw.softColor = Accent.color(this, R.attr.nadiAccentSoft)
            sw.quietColor = getColor(R.color.nadi_text_secondary)
            holder.addView(sw, android.widget.FrameLayout.LayoutParams(dp(44), dp(24), Gravity.CENTER))
            holder.setOnClickListener {
                val hidden = !prefs.homeHidden(block.id)
                prefs.setHomeHidden(block.id, hidden)
                sw.checked = !hidden
            }
            card.addView(holder)
        }

        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        val title = TextView(this)
        title.text = getString(block.labelRes)
        title.textSize = 16f
        title.setTypeface(title.typeface, android.graphics.Typeface.BOLD)
        title.setTextColor(getColor(R.color.tezhip_ink))
        texts.addView(title)
        val sub = TextView(this)
        sub.text = getString(block.subRes)
        sub.textSize = 13f
        sub.setTypeface(sub.typeface, android.graphics.Typeface.BOLD)
        sub.setTextColor(getColor(R.color.nadi_text_secondary))
        texts.addView(sub)
        card.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        // مقبض الترتيب: سهمين فوق بعض، كل واحد بيحرّك السطر خطوة.
        val handle = LinearLayout(this)
        handle.orientation = LinearLayout.VERTICAL
        handle.gravity = Gravity.CENTER
        val order = HomeLayout.order(prefs)
        val at = order.indexOf(block.id)
        fun arrow(up: Boolean, enabled: Boolean): TextView {
            val tv = TextView(this)
            tv.text = if (up) "\u25B2" else "\u25BC"
            tv.textSize = 12f
            tv.gravity = Gravity.CENTER
            tv.setTextColor(if (enabled) Accent.color(this) else getColor(R.color.nadi_text_secondary))
            tv.setPadding(dp(8), dp(2), dp(8), dp(2))
            if (enabled) tv.setOnClickListener { HomeLayout.move(prefs, block.id, up); build() }
            return tv
        }
        handle.addView(arrow(true, at > 1))
        handle.addView(arrow(false, at in 1 until order.size - 1))
        card.addView(handle)

        // السحب: الإصبع على المقبض بيحرّك السطر، والنزول بين سطرين بيغيّر مكانه.
        // السحب: السطر بيتحرك مع الإصبع، وبنعيد ترتيب الـviews نفسها بدل ما نعيد
        // بناء القائمة — إعادة البناء كانت بتشيل السطر من تحت الإصبع فالإيماءة
        // بتقطع بعد أول خطوة.
        handle.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    card.alpha = 0.8f
                    card.elevation = dp(6).toFloat()
                    true
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    if (block.id != "hero") {
                        val loc = IntArray(2)
                        column.getLocationOnScreen(loc)
                        val y = ev.rawY - loc[1]
                        var target = column.childCount - 1
                        for (i in 0 until column.childCount) {
                            val child = column.getChildAt(i)
                            if (y < child.top + child.height / 2f) { target = i; break }
                        }
                        val current = HomeLayout.order(prefs).indexOf(block.id)
                        if (target != current && target in 1 until column.childCount) {
                            HomeLayout.moveTo(prefs, block.id, target)
                            // Taking the card out and putting it back is a change to the
                            // view tree. Doing it inside the touch event lands it in the
                            // middle of a frame, and the traversal then walks a child list
                            // that changed under it. The move is applied on the next frame.
                            if (movePending != block.id) {
                                movePending = block.id
                                column.post {
                                    movePending = null
                                    val at = HomeLayout.order(prefs).indexOf(block.id)
                                    if (at in 0 until column.childCount && card.parent === column) {
                                        column.removeView(card)
                                        column.addView(card, at)
                                    }
                                }
                            }
                        }
                    }
                    true
                }
                android.view.MotionEvent.ACTION_UP,
                android.view.MotionEvent.ACTION_CANCEL -> {
                    card.alpha = 1f
                    card.elevation = 0f
                    // The list is rebuilt after this frame, not inside the touch that
                    // ended the drag.
                    column.post { build() }
                    true
                }
                else -> false
            }
        }
        return card
    }

    private fun saveButton(): android.widget.TextView {
        val tv = android.widget.TextView(this)
        tv.text = getString(R.string.home_customise_save)
        tv.textSize = 16f
        tv.gravity = Gravity.CENTER
        tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
        tv.setTextColor(Accent.color(this, R.attr.nadiOnAccent))
        tv.setBackgroundResource(R.drawable.bg_pill_on)
        tv.setPadding(0, dp(15), 0, dp(15))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(6)
        tv.layoutParams = lp
        tv.setOnClickListener {
            // الحفظ بيحصل مع كل حركة، والزرار بيقفل الشاشة على الترتيب النهائي.
            HomeLayout.apply(this, prefs)
            finish()
        }
        return tv
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
