package com.temoogin.nadi

import android.content.Intent
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * The two chips at the top of the reading screens: the face and the writing
 * style, with the current choice written on each.
 *
 * They are the same pickers الإعدادات opens — the face picker screen and the
 * script dialog — so there is one implementation of each choice and no second
 * place to keep in step.
 */
object ReadingTools {

    fun bind(activity: AppCompatActivity, prefs: Prefs, onChanged: () -> Unit) {
        activity.findViewById<TextView>(R.id.tvToolsFont)?.setOnClickListener {
            activity.startActivity(Intent(activity, FontsActivity::class.java))
        }
        activity.findViewById<TextView>(R.id.tvToolsScript)?.setOnClickListener {
            SettingsDialogs.script(activity, prefs) {
                refresh(activity, prefs)
                onChanged()
            }
        }
        refresh(activity, prefs)
    }

    /** Safe on a screen without the chips: the adhkar page has none now. */
    fun refresh(activity: AppCompatActivity, prefs: Prefs) {
        activity.findViewById<TextView>(R.id.tvToolsFont)?.text = activity.getString(
            R.string.tools_font, activity.getString(QuranFonts.nameRes(prefs.quranFont()))
        )
        activity.findViewById<TextView>(R.id.tvToolsScript)?.text = activity.getString(
            R.string.tools_script, QuranScripts.label(activity, prefs.quranScript())
        )
    }
}
