package com.temoogin.nadi

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * The one screen a new install sees: the faces by their look, the writing style,
 * and the three permissions with the reason for each.
 *
 * Nothing here is required. Every part can be skipped, the app works without any
 * of it (with the delay risk that comes from a missing permission), and every
 * choice here can be changed later from الإعدادات, where the same pickers live.
 */
class WelcomeActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var fontList: LinearLayout
    private lateinit var scriptList: LinearLayout
    private lateinit var permList: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_welcome)
        prefs = Prefs(this)
        fontList = findViewById(R.id.fontList)
        scriptList = findViewById(R.id.scriptList)
        permList = findViewById(R.id.permList)

        buildFonts()
        buildScripts()
        buildPermissions()

        findViewById<View>(R.id.btnWelcomeStart).setOnClickListener { finish() }
    }

    private fun buildFonts() {
        val sample = getString(R.string.home_ayah)
        val inflater = LayoutInflater.from(this)
        for (id in QuranFonts.all) {
            val row = inflater.inflate(R.layout.item_welcome_font, fontList, false)
            row.findViewById<TextView>(R.id.tvWelcomeFontName).text =
                getString(QuranFonts.nameRes(id))
            val preview = row.findViewById<TextView>(R.id.tvWelcomeFontSample)
            preview.text = sample
            QuranFonts.typeface(this, id)?.let { preview.typeface = it }
            row.setOnClickListener {
                prefs.setQuranFont(id)
                markFonts()
            }
            row.tag = id
            fontList.addView(row)
        }
        markFonts()
    }

    private fun markFonts() {
        val chosen = prefs.quranFont()
        for (i in 0 until fontList.childCount) {
            val row = fontList.getChildAt(i)
            row.findViewById<View>(R.id.tvWelcomeFontPicked).visibility =
                if (row.tag == chosen) View.VISIBLE else View.GONE
        }
    }

    private fun buildScripts() {
        val inflater = LayoutInflater.from(this)
        for (id in QuranScripts.all) {
            val row = inflater.inflate(R.layout.item_welcome_script, scriptList, false)
            row.findViewById<TextView>(R.id.tvWelcomeScriptName).text =
                QuranScripts.label(this, id)
            row.tag = id
            row.setOnClickListener {
                prefs.setQuranScript(id)
                markScripts()
            }
            scriptList.addView(row)
        }
        markScripts()
    }

    private fun markScripts() {
        val chosen = prefs.quranScript()
        for (i in 0 until scriptList.childCount) {
            val row = scriptList.getChildAt(i)
            row.findViewById<View>(R.id.tvWelcomeScriptPicked).visibility =
                if (row.tag == chosen) View.VISIBLE else View.GONE
        }
    }

    private fun buildPermissions() {
        val inflater = LayoutInflater.from(this)
        addPermission(
            inflater,
            getString(R.string.welcome_perm_notif_title),
            getString(R.string.welcome_perm_notif_why),
            granted = notificationsGranted()
        ) { askNotifications() }
        addPermission(
            inflater,
            getString(R.string.welcome_perm_alarm_title),
            getString(R.string.welcome_perm_alarm_why),
            granted = exactAlarmsAllowed()
        ) { askExactAlarms() }
        addPermission(
            inflater,
            getString(R.string.welcome_perm_battery_title),
            getString(R.string.welcome_perm_battery_why),
            granted = PowerHelp.isExempt(this)
        ) { askBattery() }
    }

    private fun addPermission(
        inflater: LayoutInflater,
        title: String,
        why: String,
        granted: Boolean,
        ask: () -> Unit
    ) {
        val row = inflater.inflate(R.layout.item_welcome_perm, permList, false)
        row.findViewById<TextView>(R.id.tvWelcomePermTitle).text = title
        row.findViewById<TextView>(R.id.tvWelcomePermWhy).text = why
        val button = row.findViewById<TextView>(R.id.btnWelcomePermAsk)
        if (granted) {
            button.text = getString(R.string.welcome_perm_done)
            button.isEnabled = false
        } else {
            button.text = getString(R.string.welcome_perm_ask)
            button.setOnClickListener { ask() }
        }
        permList.addView(row)
    }

    private fun notificationsGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun askNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
        }
    }

    private fun exactAlarmsAllowed(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return true
        return manager.canScheduleExactAlarms()
    }

    private fun askExactAlarms() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        // The system screen that grants exact alarms, checked for resolving before
        // it is started: a button that silently does nothing is worse than a
        // sentence telling him where to tap.
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
            .setData(android.net.Uri.parse("package:$packageName"))
        val opens = try {
            startActivity(intent); true
        } catch (t: Throwable) {
            false
        }
        if (!opens) PowerHelp.appDetails(this)
    }

    private fun askBattery() {
        if (!PowerHelp.ask(this)) PowerHelp.appDetails(this)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_NOTIF) {
            // The rows are rebuilt from the real state, never from what was asked.
            permList.removeAllViews()
            buildPermissions()
        }
    }

    override fun onResume() {
        super.onResume()
        Accent.check(this)
        // Coming back from a system screen: show what is actually granted now.
        if (permList.childCount > 0) {
            permList.removeAllViews()
            buildPermissions()
        }
    }

    companion object {
        private const val REQ_NOTIF = 21

        /**
         * Opens the welcome screen once per install. The flag is set as the screen
         * opens, so a dismiss, a back press or a crash on it still counts as seen
         * and the app is never held behind it.
         */
        fun showIfFirstRun(activity: AppCompatActivity, prefs: Prefs) {
            if (prefs.welcomeDone()) return
            prefs.setWelcomeDone(true)
            try {
                activity.startActivity(Intent(activity, WelcomeActivity::class.java))
            } catch (t: Throwable) {
                // a welcome screen is never a reason for the app not to open
            }
        }
    }
}
