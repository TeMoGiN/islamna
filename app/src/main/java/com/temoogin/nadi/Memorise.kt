package com.temoogin.nadi

import android.content.Context
import java.util.Calendar

/**
 * خطة الحفظ: a surah, a daily portion, and what he has memorised — with a simple
 * spaced review: what he memorised comes back after a day, then 3, then 7, then 14,
 * then 30. Everything is on the phone; nothing is uploaded and nothing needs the
 * network.
 *
 * A missed day is not punished: nothing is reset, the due review simply stays due
 * and the screen says that a day passed.
 */
object Memorise {

    private const val FILE = "nadi_memorise"

    /** The days between reviews, in order: after each one the next is longer. */
    val INTERVALS = intArrayOf(1, 3, 7, 14, 30)

    data class Plan(
        val surah: Int,
        val from: Int,
        val to: Int,
        val perDay: Int,
        val hour: Int,
        val minute: Int,
        val remind: Boolean
    )

    /** One memorised ayah: how far it is in the review ladder, and when it was last seen. */
    data class Mark(val ayah: Int, val stage: Int, val lastDay: Int)

    private fun sp(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun plan(context: Context): Plan? {
        val p = sp(context)
        val surah = p.getInt("surah", 0)
        if (surah <= 0) return null
        return Plan(
            surah = surah,
            from = p.getInt("from", 1),
            to = p.getInt("to", 1),
            perDay = p.getInt("per_day", 5),
            hour = p.getInt("hour", 20),
            minute = p.getInt("minute", 0),
            remind = p.getBoolean("remind", true)
        )
    }

    fun savePlan(context: Context, plan: Plan) {
        sp(context).edit()
            .putInt("surah", plan.surah)
            .putInt("from", plan.from)
            .putInt("to", plan.to)
            .putInt("per_day", plan.perDay)
            .putInt("hour", plan.hour)
            .putInt("minute", plan.minute)
            .putBoolean("remind", plan.remind)
            .commit()
    }

    fun clearPlan(context: Context) {
        sp(context).edit().clear().commit()
    }

    /** ayah -> mark, as one compact string: "12:0:4480,13:2:4475". */
    fun marks(context: Context): Map<Int, Mark> {
        val raw = sp(context).getString("marks", "") ?: ""
        val out = LinkedHashMap<Int, Mark>()
        for (part in raw.split(",")) {
            val bits = part.trim().split(":")
            if (bits.size != 3) continue
            val ayah = bits[0].toIntOrNull() ?: continue
            val stage = bits[1].toIntOrNull() ?: continue
            val day = bits[2].toIntOrNull() ?: continue
            out[ayah] = Mark(ayah, stage, day)
        }
        return out
    }

    private fun write(context: Context, marks: Map<Int, Mark>) {
        val text = marks.values.sortedBy { it.ayah }
            .joinToString(",") { "${it.ayah}:${it.stage}:${it.lastDay}" }
        sp(context).edit().putString("marks", text).commit()
    }

    fun isMemorised(context: Context, ayah: Int): Boolean = ayah in marks(context)

    /** perDay < 0 means ربع: about two pages from where he is. */
    fun portion(context: Context, plan: Plan): List<Int> {
        val known = marks(context)
        val remaining = (plan.from..plan.to).filter { it !in known }
        if (remaining.isEmpty()) return emptyList()
        if (plan.perDay > 0) return remaining.take(plan.perDay)
        val startPage = Mushaf.pageOf(context, plan.surah, remaining.first())
        return remaining.takeWhile {
            Mushaf.pageOf(context, plan.surah, it) <= startPage + 2
        }
    }

    /** Everything he has memorised in this surah, newest last. */
    fun progress(context: Context, plan: Plan): Int =
        marks(context).keys.count { it in plan.from..plan.to }

    /** The day this ayah comes back, from the ladder and the day it was last seen. */
    fun dueDay(mark: Mark): Int = mark.lastDay + INTERVALS[mark.stage.coerceIn(0, INTERVALS.size - 1)]

    /** What is due for review today (or overdue), oldest first. */
    fun due(context: Context, plan: Plan): List<Int> {
        val today = dayKey()
        return marks(context).values
            .filter { it.ayah in plan.from..plan.to && dueDay(it) <= today }
            .sortedBy { dueDay(it) }
            .map { it.ayah }
    }

    /** How many days late the oldest due review is; 0 when nothing is late. */
    fun daysLate(context: Context, plan: Plan): Int {
        val today = dayKey()
        val worst = marks(context).values
            .filter { it.ayah in plan.from..plan.to }
            .minOfOrNull { dueDay(it) } ?: return 0
        return (today - worst).coerceAtLeast(0)
    }

    /** «حفظت الورد»: the ayahs enter the ladder at the first step. */
    fun markDone(context: Context, ayahs: List<Int>) {
        if (ayahs.isEmpty()) return
        val marks = marks(context).toMutableMap()
        val today = dayKey()
        for (a in ayahs) marks[a] = Mark(a, 0, today)
        write(context, marks)
        val p = sp(context)
        val last = p.getInt("last_day", -1)
        val streak = p.getInt("streak", 0)
        if (last != today) {
            val next = if (last == today - 1) streak + 1 else 1
            p.edit().putInt("last_day", today).putInt("streak", next).commit()
        }
    }

    /** «راجعت المستحق»: each reviewed ayah moves one step up the ladder. */
    fun markReviewed(context: Context, ayahs: List<Int>) {
        if (ayahs.isEmpty()) return
        val marks = marks(context).toMutableMap()
        val today = dayKey()
        for (a in ayahs) {
            val old = marks[a] ?: continue
            marks[a] = Mark(a, (old.stage + 1).coerceAtMost(INTERVALS.size - 1), today)
        }
        write(context, marks)
    }

    fun undo(context: Context, ayah: Int) {
        val marks = marks(context).toMutableMap()
        marks.remove(ayah)
        write(context, marks)
    }

    fun streak(context: Context): Int = sp(context).getInt("streak", 0)

    /** A day number that only moves forward: year × 1000 + day of year. */
    fun dayKey(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }

    /** The page the next new portion starts on. */
    fun pageOf(context: Context, plan: Plan): Int {
        val next = portion(context, plan).firstOrNull() ?: plan.to
        return Mushaf.pageOf(context, plan.surah, next)
    }
}
