package com.temoogin.nadi

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import java.io.File

/**
 * The update download, handed to Android's own downloader.
 *
 * A download started from a screen dies with that screen: the thread is in the
 * activity, so switching apps, closing the page or locking the phone stops it.
 * The system downloader is a job the app does not own, so it keeps going through
 * all of that, shows its own progress notification, and needs no permission the
 * app does not already have.
 *
 * What stays ours: the file is this app's own APK (the signature is checked
 * before anything is installed) and the install prompt is the app's own.
 */
object UpdateDownload {

    private const val KEY_ID = "update_dl_id"
    private const val KEY_TAG = "update_dl_tag"
    private const val KEY_NAME = "update_dl_name"

    fun start(context: Context, tag: String, apkUrl: String): Boolean {
        val manager = context.getSystemService(DownloadManager::class.java) ?: return false
        val name = "islamna-$tag.apk"
        // A stale file with the same name would make the system downloader fail
        // with a destination error, so it goes first.
        runCatching { file(context, name).delete() }
        val request = DownloadManager.Request(Uri.parse(apkUrl))
            .setTitle(context.getString(R.string.update_dl_title, tag))
            .setDescription(context.getString(R.string.update_dl_desc))
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, name)
        val id = manager.enqueue(request)
        Prefs(context).setUpdateDownload(id, tag, name)
        return id > 0
    }

    private fun file(context: Context, name: String): File =
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), name)

    /** The APK of a finished download, or null while it is still running. */
    fun finished(context: Context): File? {
        val id = Prefs(context).updateDownloadId()
        val name = Prefs(context).updateDownloadName() ?: return null
        if (id <= 0L) return null
        val manager = context.getSystemService(DownloadManager::class.java) ?: return null
        val query = DownloadManager.Query().setFilterById(id)
        val cursor = runCatching { manager.query(query) }.getOrNull() ?: return null
        cursor.use {
            if (!it.moveToFirst()) return null
            val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val bytes = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val mime = it.getString(it.getColumnIndexOrThrow(DownloadManager.COLUMN_MEDIA_TYPE))
            val local = it.getString(it.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
            android.util.Log.i(
                "IslamnaUpdate",
                "download $id: status=$status bytes=$bytes type=$mime local=$local name=$name"
            )
            if (status != DownloadManager.STATUS_SUCCESSFUL) return null
        }
        val apk = file(context, name)
        android.util.Log.i("IslamnaUpdate", "download file: ${apk.absolutePath} exists=${apk.exists()} length=${apk.length()}")
        return if (apk.exists() && apk.length() > 0) apk else null
    }

    fun isRunning(context: Context): Boolean {
        val id = Prefs(context).updateDownloadId()
        if (id <= 0L) return false
        val manager = context.getSystemService(DownloadManager::class.java) ?: return false
        val cursor = runCatching { manager.query(DownloadManager.Query().setFilterById(id)) }.getOrNull()
            ?: return false
        cursor.use {
            if (!it.moveToFirst()) return false
            val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            return status == DownloadManager.STATUS_RUNNING || status == DownloadManager.STATUS_PENDING ||
                status == DownloadManager.STATUS_PAUSED
        }
    }

    fun tag(context: Context): String? = Prefs(context).updateDownloadTag()

    fun clear(context: Context) {
        val id = Prefs(context).updateDownloadId()
        val name = Prefs(context).updateDownloadName()
        if (id > 0L) {
            runCatching {
                context.getSystemService(DownloadManager::class.java)?.remove(id)
            }
        }
        if (name != null) runCatching { file(context, name).delete() }
        Prefs(context).setUpdateDownload(0L, null, null)
    }
}
