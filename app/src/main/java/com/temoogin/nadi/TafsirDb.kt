package com.temoogin.nadi

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * التفاسير الأربعة: قاعدة بيانات واحدة تأتي مضغوطة مع التطبيق، تُفكّ أول مرة إلى مجلد
 * قواعد البيانات في الجهاز ثم تُقرأ للقراءة فقط. لا شيء يُنزَّل من الشبكة.
 *
 * النص يُقرأ من `tafsir_passage`، وهي صف لكل مقطع: المقطع قد يغطي عدة آيات، فالتفسير يظهر
 * مرة واحدة تحت الآية التي يبدأ عندها بدل أن يتكرر على كل آية فيه.
 */
object TafsirDb {

    private const val ASSET = "tafsir.db"
    private const val DB_NAME = "tafsir.db"

    /** الأسماء كما هي في القاعدة، وبها يُطلب التفسير. */
    val names = listOf(
        "التفسير الميسر",
        "تفسير السعدي",
        "تفسير البغوي",
        "المختصر في التفسير"
    )

    /** التعريف الذي يظهر تحت اسم التفسير. */
    fun author(name: String): Int = when (name) {
        "التفسير الميسر" -> R.string.tafsir_by_moyassar
        "تفسير السعدي" -> R.string.tafsir_by_saadi
        "تفسير البغوي" -> R.string.tafsir_by_baghawy
        else -> R.string.tafsir_by_mukhtasar
    }

    data class Passage(val from: Int, val to: Int, val text: String)

    @Volatile
    private var opened: SQLiteDatabase? = null

    /**
     * The database, unpacked the first time it is asked for. The file is written under a
     * temporary name and renamed into place, so a phone that dies mid-unpack leaves no
     * half database behind: the next open simply unpacks again.
     */
    fun ensure(context: Context): SQLiteDatabase? {
        opened?.let { if (it.isOpen) return it }
        synchronized(this) {
            opened?.let { if (it.isOpen) return it }
            val file = context.getDatabasePath(DB_NAME)
            try {
                // The packaged database's own length: an install carrying an older copy
                // (the four-tafsir build) replaces it instead of keeping the stale file.
                val wanted = try {
                    context.assets.openFd(ASSET).use { it.length }
                } catch (t: Throwable) {
                    0L
                }
                if (!file.exists() || (wanted > 0L && file.length() != wanted) ||
                    (wanted == 0L && file.length() < 5_000_000L)
                ) {
                    file.parentFile?.mkdirs()
                    val temp = File(file.parentFile, "$DB_NAME.tmp")
                    // The database ships in the APK already unpacked (the build unpacks a
                    // .gz asset by itself), so it is copied as it is, never gunzipped here.
                    context.assets.open(ASSET).use { raw ->
                        temp.outputStream().use { out -> raw.copyTo(out, 64 * 1024) }
                    }
                    if (file.exists()) file.delete()
                    if (!temp.renameTo(file)) {
                        temp.delete()
                        return null
                    }
                }
                val database = SQLiteDatabase.openDatabase(
                    file.path, null, SQLiteDatabase.OPEN_READONLY
                )
                opened = database
                return database
            } catch (t: Throwable) {
                return null
            }
        }
    }

    /** The passage that covers this verse in one tafsir, or null when there is none. */
    fun passage(context: Context, surah: Int, ayah: Int, name: String): Passage? {
        val database = ensure(context) ?: return null
        return try {
            database.rawQuery(
                "SELECT from_aya, to_aya, text FROM tafsir_passage " +
                    "WHERE sura=? AND from_aya<=? AND to_aya>=? AND name=? LIMIT 1",
                arrayOf(surah.toString(), ayah.toString(), ayah.toString(), name)
            ).use { cursor ->
                if (!cursor.moveToFirst()) return null
                Passage(cursor.getInt(0), cursor.getInt(1), cursor.getString(2))
            }
        } catch (t: Throwable) {
            null
        }
    }
}
