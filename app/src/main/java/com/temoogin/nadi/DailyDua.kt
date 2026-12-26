package com.temoogin.nadi

import android.content.Context
import java.util.Calendar

/**
 * دعاء اليوم: one du'a from جوامع الدعاء, the same for the whole day, read from the
 * adhkar the app already ships — nothing added to the app and nothing downloaded.
 *
 * The day decides which one: the day of the year modulo the set, so it walks the set
 * in order and starts again next year.
 */
object DailyDua {

    fun today(context: Context): Adhkar.Item? {
        val items = Adhkar.set(context, Adhkar.KIND_JAWAMI)
        if (items.isEmpty()) return null
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return items[day % items.size]
    }
}
