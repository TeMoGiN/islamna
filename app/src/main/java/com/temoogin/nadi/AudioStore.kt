package com.temoogin.nadi

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * التحميل الاختياري: a surah is downloaded ayah by ayah into the app's own folder, so it
 * plays afterwards with no network. Nothing is downloaded until the button is pressed.
 */
object AudioStore {

    private fun dir(context: Context, reciter: Reciters.Reciter, surah: Int): File =
        File(File(File(context.filesDir, "quran-audio"), reciter.id), String.format(java.util.Locale.ROOT, "%03d", surah))

    fun file(context: Context, reciter: Reciters.Reciter, surah: Int, ayah: Int): File =
        File(dir(context, reciter, surah), String.format(java.util.Locale.ROOT, "%03d", ayah) + ".mp3")

    fun has(context: Context, reciter: Reciters.Reciter, surah: Int, ayah: Int): Boolean =
        file(context, reciter, surah, ayah).let { it.isFile && it.length() > 1024 }

    /** How many of the surah's ayahs are already on the device. */
    fun saved(context: Context, reciter: Reciters.Reciter, surah: Int): Int {
        val count = Quran.index(context).firstOrNull { it.number == surah }?.ayahCount ?: 0
        var n = 0
        for (a in 1..count) if (has(context, reciter, surah, a)) n++
        return n
    }

    /**
     * Drops the files of a reciter whose voice was replaced, so the old recording can
     * never play under the new name. Runs once; the flag keeps it from repeating.
     */
    fun clearReplaced(context: Context) {
        val prefs = ListenPrefs(context)
        if (prefs.replacedCleared()) return
        File(File(context.filesDir, "quran-audio"), "ar.minshawi").deleteRecursively()
        prefs.setReplacedCleared()
    }

    fun delete(context: Context, reciter: Reciters.Reciter, surah: Int) {
        dir(context, reciter, surah).deleteRecursively()
    }

    /** Downloads what is missing. [onProgress] gets (done, total) on the calling thread. */
    fun download(
        context: Context,
        reciter: Reciters.Reciter,
        surah: Int,
        onProgress: (Int, Int) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): Int {
        val count = Quran.index(context).firstOrNull { it.number == surah }?.ayahCount ?: 0
        var done = 0
        for (a in 1..count) {
            if (isCancelled()) break
            if (!has(context, reciter, surah, a)) {
                val target = file(context, reciter, surah, a)
                target.parentFile?.mkdirs()
                val temp = File(target.parentFile, target.name + ".part")
                try {
                    val connection = URL(Reciters.url(context, reciter, surah, a)).openConnection() as HttpURLConnection
                    connection.connectTimeout = 20000
                    connection.readTimeout = 30000
                    connection.setRequestProperty("User-Agent", "Islamna/" + context.packageName)
                    connection.inputStream.use { input ->
                        temp.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (temp.length() > 1024) {
                        if (target.exists()) target.delete()
                        temp.renameTo(target)
                    } else {
                        temp.delete()
                    }
                } catch (t: Throwable) {
                    temp.delete()
                }
            }
            if (has(context, reciter, surah, a)) done++
            onProgress(done, count)
        }
        return done
    }
}
