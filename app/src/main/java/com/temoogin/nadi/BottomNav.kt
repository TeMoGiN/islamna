package com.temoogin.nadi

import android.content.Intent
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * الشريط السفلي: one bar, the same on every main screen, so the app's five doors sit
 * in the same place wherever he is. It is attached in code rather than pasted into
 * five layouts: the strip is identical everywhere by construction, and a screen that
 * is not one of the five simply does not call this.
 */
object BottomNav {

    const val HOME = "home"
    const val PRAYER = "prayer"
    const val QURAN = "quran"
    const val ADHKAR = "adhkar"
    const val SECTIONS = "sections"

    /** The strip's own height, and the air it leaves between the last card and itself. */
    private const val BAR_DP = 56
    private const val CLEARANCE_DP = 20

    /** The container a drag on the strip is handed to: the screen's own scrolling view. */
    private fun firstScroller(view: View): View? {
        if (view is ScrollView || view is android.widget.ListView) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) firstScroller(view.getChildAt(i))?.let { return it }
        }
        return null
    }

    fun attach(activity: AppCompatActivity, current: String) {
        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val root = content.getChildAt(0) as? ViewGroup ?: return
        // Never twice: a screen that reattaches (a recreate) keeps the one bar.
        if (root.findViewById<View>(R.id.bottomNav) != null) return

        val bar = activity.layoutInflater.inflate(R.layout.view_bottom_nav, root, false)

        // The content keeps clear of the bar. The bar overlays the screen, so every
        // scrolling container under the root has to carry the bar's height at its
        // bottom, wherever it sits in the tree: the surah list is a ListView and the
        // adhkar page keeps its ScrollView inside a LinearLayout, and both were losing
        // their last line to the bar. The extra clearance on top of the bar's own height
        // is what a page whose content is only a hair taller than the screen scrolls
        // through: with none, صفحة الصلاة could be moved 21dp and no further.
        val density = activity.resources.displayMetrics.density
        val pad = ((BAR_DP + CLEARANCE_DP) * density).toInt()
        clearForBar(root, pad)

        // A drag that starts on the strip belongs to the page under it: the strip has
        // nothing scrollable inside it, so without this the bottom of every screen is a
        // dead zone where the page does not move.
        val holder = BarDragThrough(activity, firstScroller(root))
        holder.addView(
            bar,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        if (root is FrameLayout) {
            root.addView(
                holder,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM
                )
            )
        } else {
            root.addView(holder)
        }

        paint(activity, bar, current)
    }

    /** Walks the tree: any scrollable container gets the bar's height under it, and
     *  keeps drawing under it so nothing is clipped at the new padding edge. */
    private fun clearForBar(view: View, pad: Int) {
        if (view is ScrollView) {
            view.setPadding(
                view.paddingLeft, view.paddingTop,
                view.paddingRight, view.paddingBottom + pad
            )
            view.clipToPadding = false
            return
        }
        if (view is android.widget.ListView) {
            view.setPadding(
                view.paddingLeft, view.paddingTop,
                view.paddingRight, view.paddingBottom + pad
            )
            view.clipToPadding = false
            return
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) clearForBar(view.getChildAt(i), pad)
        }
    }

    private fun paint(activity: AppCompatActivity, bar: View, current: String) {
        val items = listOf(
            Triple(HOME, R.id.navHome, R.id.navHomeIcon to R.id.navHomeLabel),
            Triple(PRAYER, R.id.navPrayer, R.id.navPrayerIcon to R.id.navPrayerLabel),
            Triple(QURAN, R.id.navQuran, R.id.navQuranIcon to R.id.navQuranLabel),
            Triple(ADHKAR, R.id.navAdhkar, R.id.navAdhkarIcon to R.id.navAdhkarLabel),
            Triple(SECTIONS, R.id.navSections, R.id.navSectionsIcon to R.id.navSectionsLabel)
        )
        for ((key, rowId, icons) in items) {
            val on = key == current
            val colour = if (on) Accent.color(activity) else activity.getColor(R.color.nadi_text_secondary)
            bar.findViewById<ImageView>(icons.first).imageTintList = ColorStateList.valueOf(colour)
            bar.findViewById<TextView>(icons.second).setTextColor(colour)
            // Every tab stays pressable, including the one already lit: pressing it
            // from inside a sub-page is how he gets back to that tab's own list, and
            // CLEAR_TOP pops whatever sits above it. At the root the same press lands
            // on the activity that is already on top, which changes nothing.
            val row = bar.findViewById<View>(rowId)
            row.setOnClickListener { go(activity, key) }
        }
    }

    /** Where each door leads. الصلاة is still the same screen as الرئيسية until the
     *  prayer tab is split out; the bar says so by lighting the tab it is actually on. */
    private fun go(activity: AppCompatActivity, key: String) {
        val target: Intent = when (key) {
            PRAYER -> Intent(activity, PrayerActivity::class.java)
            QURAN -> Intent(activity, QuranActivity::class.java)
            // الأذكار: the tab opens the list of sets, and he picks from it.
            ADHKAR -> Intent(activity, AdhkarSectionsActivity::class.java)
            SECTIONS -> Intent(activity, SectionsActivity::class.java)
            else -> Intent(activity, MainActivity::class.java)
        }
        target.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        activity.startActivity(target)
        activity.overridePendingTransition(0, 0)
    }
}
