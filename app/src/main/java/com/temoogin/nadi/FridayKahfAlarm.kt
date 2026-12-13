package com.temoogin.nadi

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import java.util.Calendar
import java.util.TimeZone

/**
 * The Friday reminder for سورة الكهف: one notification, an hour after Jumu'ah, and
 * only if he has not already read the surah that day.
 *
 * Jumu'ah is the day's own dhuhr for his place, so the hour moves with the season the
 * way the prayer times do. Nothing repeats: the alarm books the next Friday once it
 * has fired, and the same notification id is reused so nothing stacks.
 */
object FridayKahfAlarm {

    private const val CHANNEL = "kahf_friday"
    private const val ID = 4402
    private const val REQ = 4501
    const val ACTION = "com.temoogin.nadi.KAHF_FRIDAY"

    /** An hour after the Friday prayer. */
    private const val AFTER_JUMUAH_HOURS = 1.0

    /** Books the next Friday, and does nothing if the app has no place yet. */
    fun scheduleAll(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val at = nextFireAt(context) ?: return
        val pi = PendingIntent.getBroadcast(
            context, REQ,
            Intent(context, KahfFridayReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
    }

    /** The next Friday's dhuhr plus an hour, in the chosen place's own clock. */
    fun nextFireAt(context: Context, now: Long = System.currentTimeMillis()): Long? {
        val prefs = Prefs(context)
        val city = prefs.city()
        val method = prefs.method()
        val tz = TimeZone.getTimeZone(city.timeZone)
        val settings = PrayerMath.Settings(
            fajrAngle = method.fajrAngle,
            ishaAngle = if (method.ishaAngle <= 0.0) 17.5 else method.ishaAngle,
            asrFactor = if (prefs.hanafi()) 2.0 else 1.0,
            adjustFajr = prefs.adjust("fajr"),
            adjustDhuhr = prefs.adjust("dhuhr"),
            adjustAsr = prefs.adjust("asr"),
            adjustMaghrib = prefs.adjust("maghrib"),
            adjustIsha = prefs.adjust("isha")
        )
        for (shift in 0..8) {
            val cal = Calendar.getInstance(tz)
            cal.timeInMillis = now
            cal.add(Calendar.DAY_OF_MONTH, shift)
            if (cal.get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY) continue
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val midnight = cal.timeInMillis
            val offset = tz.getOffset(midnight) / 3_600_000.0
            val times = runCatching {
                PrayerMath.forDate(
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH),
                    city.latitude, city.longitude, offset, settings
                )
            }.getOrNull() ?: continue
            if (!times.valid) continue
            val at = midnight + Math.round((times.dhuhr + AFTER_JUMUAH_HOURS) * 3_600_000.0)
            if (at > now) return at
        }
        return null
    }

    /** Today, in the place's own calendar, so the day is the day he is living in. */
    fun dayKey(context: Context, now: Long = System.currentTimeMillis()): String {
        val tz = TimeZone.getTimeZone(Prefs(context).city().timeZone)
        val c = Calendar.getInstance(tz)
        c.timeInMillis = now
        return "%04d-%02d-%02d".format(
            c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Called by the reader: he has الكهف in front of him, so today's reminder is done. */
    fun markRead(context: Context) {
        Prefs(context).setKahfReadDay(dayKey(context))
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.cancel(ID)
        }
    }

    fun readToday(context: Context): Boolean =
        Prefs(context).kahfReadDay() == dayKey(context)

    /** The alarm fired: show it once, unless he has read the surah or turned notices off. */
    fun onFire(context: Context) {
        try {
            if (readToday(context)) return
            if (!notificationsAllowed(context)) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                manager.getNotificationChannel(CHANNEL) == null
            ) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL,
                        context.getString(R.string.kahf_channel),
                        NotificationManager.IMPORTANCE_DEFAULT
                    )
                )
            }
            val open = PendingIntent.getActivity(
                context, ID,
                Intent(context, MushafActivity::class.java)
                    .putExtra(MushafActivity.EXTRA_PAGE, Mushaf.pageOf(context, 18, 1)),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(R.string.kahf_notification_title))
                .setContentText(context.getString(R.string.kahf_notification_body))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()
            runCatching { manager.notify(ID, notification) }
        } finally {
            // The next Friday is booked whether or not this one showed anything.
            scheduleAll(context)
        }
    }

    private fun notificationsAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }
}

/** Wakes the app on Friday afternoon; the work itself is in [FridayKahfAlarm]. */
class KahfFridayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == FridayKahfAlarm.ACTION) FridayKahfAlarm.onFire(context)
    }
}
