package com.temoogin.nadi

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.security.MessageDigest

/**
 * The adhan recordings the app can play.
 *
 * One recording is bundled so the app works offline with nothing downloaded.
 * Every other recording is one entry in `assets/adhan_sounds.json`: an id, the
 * muezzin, the mosque, and one download URL. Adding a cleared recording means
 * adding an entry there; no code changes.
 *
 * A downloaded recording lives in the app's own storage. A download that fails,
 * is cut short, or does not match the size or digest it declared is deleted, and
 * the selection falls back to the bundled recording — a broken file can never be
 * what plays at prayer time.
 */
object AdhanSounds {

    const val BUNDLED = "bundled"

    data class Sound(
        val id: String,
        val muezzin: String,
        val mosque: String,
        val url: String,
        val bytes: Long,
        val sha256: String
    )

    fun all(context: Context): List<Sound> = try {
        val text = context.assets.open(FILE).bufferedReader().use { it.readText() }
        val array = JSONObject(text).optJSONArray("sounds") ?: return emptyList()
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").trim()
            val url = o.optString("url").trim()
            if (id.isEmpty() || id == BUNDLED || url.isEmpty()) return@mapNotNull null
            Sound(
                id = id,
                muezzin = o.optString("muezzin").trim(),
                mosque = o.optString("mosque").trim(),
                url = url,
                bytes = o.optLong("bytes", 0L),
                sha256 = o.optString("sha256").trim().lowercase()
            )
        }
    } catch (t: Throwable) {
        emptyList()
    }

    fun byId(context: Context, id: String): Sound? = all(context).firstOrNull { it.id == id }

    /**
     * A recording that ships inside the app. The raw resource is looked up by name rather
     * than referenced as `R.raw.*`, so a build that does not carry the file still compiles
     * and simply does not list it — the screen never offers a recording it cannot play.
     */
    data class Packed(val id: String, val titleRes: Int, val rawName: String)

    private val packedList = listOf(
        Packed("haram", R.string.adhan_name_haram, "adhan_haram"),
        Packed("refaat", R.string.adhan_name_refaat, "adhan_refaat"),
        Packed("nufais", R.string.adhan_name_nufais, "adhan_nufais"),
        Packed("basit", R.string.adhan_name_basit, "adhan_basit")
    )

    /** The bundled recordings this build actually carries, in the order they are shown. */
    fun packed(context: Context): List<Packed> = packedList.filter { rawOf(context, it.id) != 0 }

    /** The raw resource of a bundled recording, or 0 when this build does not carry it. */
    fun rawOf(context: Context, id: String): Int {
        val name = packedList.firstOrNull { it.id == id }?.rawName ?: return 0
        return context.resources.getIdentifier(name, "raw", context.packageName)
    }

    fun file(context: Context, id: String): File = File(File(context.filesDir, DIR), "$id.m4a")

    /** The file to play for [id], or null when the bundled recording is what plays. */
    fun playable(context: Context, id: String): File? {
        if (id == BUNDLED) return null
        val f = file(context, id)
        return if (f.exists() && f.length() > 0L) f else null
    }

    fun isDownloaded(context: Context, id: String): Boolean = playable(context, id) != null

    fun delete(context: Context, id: String) {
        runCatching { file(context, id).delete() }
    }

    /**
     * Fetches one recording into the app's own storage.
     *
     * Writes to a `.part` file and renames it only once the whole thing arrived
     * and matched what the entry declared, so an interrupted download leaves no
     * half file behind. [onDone] gets true only when the file is in place.
     */
    fun download(
        context: Context,
        sound: Sound,
        onProgress: (Int) -> Unit,
        onDone: (Boolean) -> Unit
    ) {
        Thread {
            val target = file(context, sound.id)
            val part = File(target.absolutePath + ".part")
            var ok = false
            try {
                target.parentFile?.mkdirs()
                val conn = URL(sound.url).openConnection()
                conn.connectTimeout = 20000
                conn.readTimeout = 30000
                val total = sound.bytes.takeIf { it > 0 } ?: conn.contentLengthLong
                val digest = MessageDigest.getInstance("SHA-256")
                var read = 0L
                conn.getInputStream().use { input ->
                    part.outputStream().use { out ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buffer)
                            if (n <= 0) break
                            out.write(buffer, 0, n)
                            digest.update(buffer, 0, n)
                            read += n
                            if (total > 0) onProgress(((read * 100) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
                ok = read > 0 &&
                    (total <= 0 || read == total) &&
                    (sound.sha256.isEmpty() || hex(digest.digest()) == sound.sha256)
                if (ok) {
                    if (target.exists()) target.delete()
                    ok = part.renameTo(target)
                }
            } catch (t: Throwable) {
                ok = false
            } finally {
                if (!ok) runCatching { part.delete() }
            }
            if (!ok) runCatching { target.delete() }
            onDone(ok)
        }.start()
    }

    private fun hex(bytes: ByteArray): String {
        val out = StringBuilder(bytes.size * 2)
        for (b in bytes) out.append(String.format("%02x", b))
        return out.toString()
    }

    private const val FILE = "adhan_sounds.json"
    private const val DIR = "adhan"
}
