package com.temoogin.nadi

import android.app.Activity
import android.view.View
import android.view.ViewGroup

/**
 * تخصيص الرئيسية: any block he does not want can be hidden, and the blocks can be
 * put in the order he reads in. The prayer card stays: it is the screen.
 */
object HomeLayout {

    data class Block(
        val id: String,
        val viewId: Int,
        val labelRes: Int,
        val subRes: Int,
        val canHide: Boolean = true
    )

    // سجل الصلاة تحت جدول الصلوات مباشرة، والتاريخ الهجري بعده: الترتيب الافتراضي.
    val BLOCKS = listOf(
        Block("hero", R.id.cardSky, R.string.home_block_prayer, R.string.home_block_prayer_sub, canHide = false),
        Block("prayerlog", R.id.cardPrayerLog, R.string.home_block_log, R.string.home_block_log_sub),
        Block("hijri", R.id.tvHijri, R.string.home_block_date, R.string.home_block_date_sub),
        Block("ramadan", R.id.cardRamadan, R.string.home_block_ramadan, R.string.home_block_ramadan_sub),
        Block("ayah", R.id.cardAyah, R.string.home_block_ayah, R.string.home_block_ayah_sub),
        Block("dua", R.id.cardDua, R.string.home_block_dua, R.string.home_block_dua_sub),
        Block("hadith", R.id.cardHadith, R.string.home_block_hadith, R.string.home_block_hadith_sub),
        Block("plan", R.id.cardPlan, R.string.home_block_plan, R.string.home_block_plan_sub)
    )

    private val ids = BLOCKS.map { it.id }

    /** The saved order, with any block it does not mention placed after it. */
    fun order(prefs: Prefs): List<String> {
        val saved = prefs.homeOrder().split(",").map { it.trim() }.filter { it.isNotEmpty() && it in ids }
        return saved + ids.filter { it !in saved }
    }

    /** Puts a block at a position, the way a drag lands it. */
    fun moveTo(prefs: Prefs, id: String, to: Int) {
        val list = order(prefs).toMutableList()
        val at = list.indexOf(id)
        if (at < 0) return
        // the prayer card keeps the first place: it is the screen itself, so the
        // earliest anything else can land is right after it.
        if (id == "hero") return
        val target = to.coerceIn(1, list.size - 1)
        if (target == at) return
        list.removeAt(at)
        list.add(target, id)
        prefs.setHomeOrder(list.joinToString(","))
    }

    fun move(prefs: Prefs, id: String, up: Boolean) {
        val list = order(prefs).toMutableList()
        val at = list.indexOf(id)
        if (at < 0) return
        val to = if (up) at - 1 else at + 1
        if (to < 0 || to >= list.size) return
        val moved = list.removeAt(at)
        list.add(to, moved)
        prefs.setHomeOrder(list.joinToString(","))
    }

    /** Hides what he hid and lays the blocks out in his order, on every open. */
    fun apply(activity: Activity, prefs: Prefs) {
        val column = activity.findViewById<ViewGroup>(R.id.colHome) ?: return
        for (block in BLOCKS) {
            val view = activity.findViewById<View>(block.viewId) ?: continue
            // يخفي اللي هو خفاه وبس. مايظهرش بلوك بنفسه: فيه بلوكات الشاشة نفسها
            // بتخفيها لما مفيش بيانات (آية اليوم، دعاء اليوم، خطة الحفظ)، وكان
            // إظهارها هنا بيسيب كارت فاضي على الرئيسية.
            if (block.canHide && prefs.homeHidden(block.id)) view.visibility = View.GONE
        }
        // Re-add in his order: the banners at the top keep their place, the blocks
        // below them are taken out and put back one by one. The prayer card is left
        // exactly where it is: it draws its own sky, and moving it redraws it blank.
        val reorder = {
            for (id in order(prefs)) {
                if (id == "hero") continue
                val block = BLOCKS.firstOrNull { it.id == id } ?: continue
                val view = activity.findViewById<View>(block.viewId) ?: continue
                if (view.parent !== column) continue
                column.removeView(view)
                column.addView(view)
            }
        }
        // Taking blocks out and putting them back is a change to the view tree. If the
        // screen is in the middle of a layout, it waits for the next frame instead: a
        // child list that changes during a traversal is what crashes it.
        if (column.isInLayout || column.childCount == 0) column.post { reorder() } else reorder()
    }
}
