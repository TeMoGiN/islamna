package com.temoogin.nadi

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * نسخة احتياطية: the two buttons and Android's own file picker. The app asks for no
 * storage permission: he chooses where the file goes and where it comes from.
 */
class BackupActivity : SimpleBase() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Accent.apply(this)
        setContentView(R.layout.activity_backup)
        BottomNav.attach(this, BottomNav.SECTIONS)
        status = findViewById(R.id.tvBackupStatus)
        showLast()

        findViewById<android.view.View>(R.id.btnBackupExport).setOnClickListener {
            val name = "islamna-backup-" +
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".json"
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/json")
                .putExtra(Intent.EXTRA_TITLE, name)
            startActivityForResult(intent, REQ_EXPORT)
        }

        findViewById<android.view.View>(R.id.btnBackupImport).setOnClickListener {
            status.setText(R.string.backup_import_warn)
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*")
            startActivityForResult(intent, REQ_IMPORT)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK) return
        val uri: Uri = data?.data ?: return
        when (requestCode) {
            REQ_EXPORT -> write(uri)
            REQ_IMPORT -> read(uri)
        }
    }

    private fun write(uri: Uri) {
        try {
            val text = Backup.export(this)
            contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            getSharedPreferences("backup", MODE_PRIVATE).edit()
                .putLong("last", System.currentTimeMillis()).apply()
            status.setText(R.string.backup_done)
            showLast()
        } catch (t: Throwable) {
            status.setText(R.string.backup_failed)
        }
    }

    /** When the last copy was made, so the page says something before he taps. */
    private fun showLast() {
        val last = getSharedPreferences("backup", MODE_PRIVATE).getLong("last", 0L)
        val line = findViewById<TextView>(R.id.tvBackupLast)
        line.text = if (last > 0L) {
            getString(
                R.string.backup_last_at,
                Hijri.format(this, last, true) + " · " +
                    SimpleDateFormat("HH:mm", Locale.US).format(Date(last))
            )
        } else {
            getString(R.string.backup_last_never)
        }
    }

    private fun read(uri: Uri) {
        val text = try {
            contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: ""
        } catch (t: Throwable) {
            status.setText(R.string.backup_bad_file)
            return
        }
        val format = Backup.formatOf(text)
        if (format == null) {
            status.setText(R.string.backup_bad_file)
            return
        }
        // A file written by a newer build may carry keys this one would drop on the
        // floor: refuse it instead of applying half of it.
        if (format > Backup.FORMAT) {
            NadiDialog.message(
                this,
                getString(R.string.backup_newer_title),
                getString(R.string.backup_newer_body),
                getString(R.string.backup_newer_ok)
            )
            return
        }
        askRestore(text)
    }

    /** Names what the file will replace before anything is overwritten. */
    internal fun askRestore(text: String) {
        val body = TextView(this)
        body.text = getString(R.string.backup_confirm_body)
        body.textSize = 15f
        body.setLineSpacing((3 * resources.displayMetrics.density), 1f)
        body.setTextColor(getColor(R.color.tezhip_ink))
        val pad = (4 * resources.displayMetrics.density).toInt()
        body.setPadding(pad, pad, pad, pad)
        NadiDialog.custom(
            this,
            getString(R.string.backup_confirm_title),
            body,
            getString(R.string.backup_confirm_yes),
            getString(R.string.cancel)
        ) { applyRestore(text) }
    }

    private fun applyRestore(text: String) {
        val count = try {
            Backup.restore(this, text)
        } catch (t: Throwable) {
            0
        }
        status.text =
            if (count > 0) getString(R.string.backup_restored) else getString(R.string.backup_bad_file)
        if (count > 0) {
            // The restored file carries the city, the method and the adhan switches, so
            // the alarms and the widgets have to be rebuilt from it now: otherwise a
            // fresh phone stays silent until the app is opened once.
            PrayerAlarm.scheduleAll(this)
            PrayerWidgetProvider.refresh(this)
            AyahWidgetProvider.refresh(this)
        }
    }

    private companion object {
        const val REQ_EXPORT = 21
        const val REQ_IMPORT = 22
    }
    override fun onResume() {
        super.onResume()
        Accent.check(this)
    }

}
