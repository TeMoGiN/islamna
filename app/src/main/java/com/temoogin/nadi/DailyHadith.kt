package com.temoogin.nadi

import android.content.Context
import java.util.Calendar

/**
 * حديث اليوم: حديث واحد من الأربعين النووية اللي التطبيق شايلها أصلًا — نفس الحديث
 * لليوم كله، واليوم اللي بعده اللي بعده. مفيش أي تحميل ولا اتصال.
 */
object DailyHadith {

    fun today(context: Context): Nawawi.Item? {
        val items = Nawawi.items(context)
        if (items.isEmpty()) return null
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return items[day % items.size]
    }
}
