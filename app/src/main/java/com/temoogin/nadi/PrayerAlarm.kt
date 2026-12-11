package com.temoogin.nadi

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import java.util.Calendar
import java.util.TimeZone

/**
 * Schedules one alarm per prayer for the chosen place and shows a notification
 * with the adhan sound when it fires. All local: the times come from PrayerMath.
 */
object PrayerAlarm {

    const val CH_ADHAN = "prayer_adhan"
    const val CH_NOTIFY = "prayer_notify"
    const val CH_SILENT = "prayer_silent"
    const val CH_REMINDER = "prayer_reminder"
    private const val REQ_BASE = 4200

    /** Which channel a given sound choice uses. */
    fun channelFor(sound: String): String = when (sound) {
        Prefs.SOUND_ADHAN -> AdhanService.CH_PLAY
        Prefs.SOUND_SILENT -> CH_SILENT
        else -> CH_NOTIFY
    }

    /**
     * Three channels, one per sound choice. A channel's sound is fixed once it
     * exists, so the choice picks a channel instead of editing one.
     */
    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // The adhan channel carries no sound of its own: a channel sound cannot be
        // stopped once the system starts it, and the recording runs past three
        // minutes. AdhanService plays it and its notification stops it.
        if (manager.getNotificationChannel(AdhanService.CH_PLAY) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    AdhanService.CH_PLAY,
                    context.getString(R.string.channel_adhan_play),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.channel_adhan_play_desc)
                    setSound(null, null)
                    enableVibration(true)
                }
            )
        }
        if (manager.getNotificationChannel(CH_NOTIFY) == null) {
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            manager.createNotificationChannel(
                NotificationChannel(CH_NOTIFY, context.getString(R.string.sound_notify), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = context.getString(R.string.channel_prayer_desc)
                    if (sound != null) setSound(sound, attrs)
                    enableVibration(true)
                }
            )
        }
        if (manager.getNotificationChannel(CH_REMINDER) == null) {
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            manager.createNotificationChannel(
                NotificationChannel(CH_REMINDER, context.getString(R.string.channel_reminder), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.channel_reminder_desc)
                    if (sound != null) setSound(sound, attrs)
                    enableVibration(false)
                }
            )
        }
        if (manager.getNotificationChannel(CH_SILENT) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CH_SILENT, context.getString(R.string.sound_silent), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = context.getString(R.string.channel_prayer_desc)
                    setSound(null, null)
                    enableVibration(true)
                }
            )
        }
    }

    /** Books the next alarm for every prayer still ahead today, plus tomorrow's fajr. */
    fun scheduleAll(context: Context) {
        ensureChannels(context)
        val prefs = Prefs(context)
        val city = prefs.city()
        val method = prefs.method()
        val hanafi = prefs.hanafi()
        val tz = TimeZone.getTimeZone(city.timeZone)
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()

        fun book(dayShift: Int) {
            val cal = Calendar.getInstance(tz)
            cal.add(Calendar.DAY_OF_MONTH, dayShift)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val midnight = cal.timeInMillis
            val offset = tz.getOffset(midnight) / 3_600_000.0
            val times = try {
                PrayerMath.forDate(
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
                    city.latitude, city.longitude, offset,
                    PrayerMath.Settings(
                        fajrAngle = method.fajrAngle,
                        ishaAngle = if (method.ishaAngle <= 0.0) 17.5 else method.ishaAngle,
                        asrFactor = if (hanafi) 2.0 else 1.0,
                        adjustFajr = prefs.adjust("fajr"),
                        adjustDhuhr = prefs.adjust("dhuhr"),
                        adjustAsr = prefs.adjust("asr"),
                        adjustMaghrib = prefs.adjust("maghrib"),
                        adjustIsha = prefs.adjust("isha")
                    )
                )
            } catch (t: Throwable) {
                return
            }
            // No honest times for this date and place (polar day or night).
            if (!times.valid) return
            val prayers = listOf(
                Triple(0, context.getString(R.string.fajr), times.fajr),
                Triple(1, context.getString(R.string.dhuhr), times.dhuhr),
                Triple(2, context.getString(R.string.asr), times.asr),
                Triple(3, context.getString(R.string.maghrib), times.maghrib),
                Triple(4, context.getString(R.string.isha), times.isha)
            )
            for ((idx, name, hours) in prayers) {
                val at = midnight + Math.round(hours * 3_600_000.0)
                if (at <= now + 30_000L) continue
                if (dayShift == 1 && idx != 0) continue
                val intent = Intent(context, PrayerReceiver::class.java).apply {
                    putExtra("name", name)
                    putExtra("place", city.name)
                    putExtra("time", TimeFormat.clock(hours, Prefs(context).hour24()))
                    putExtra("nightRule", times.usedNightRule && (idx == 0 || idx == 4))
                }
                val pending = PendingIntent.getBroadcast(
                    context, REQ_BASE + idx + dayShift * 10, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                try {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
                } catch (t: Throwable) {
                    manager.set(AlarmManager.RTC_WAKEUP, at, pending)
                }

                // The reminder ten minutes before, on the same exact path, so it
                // survives the phone sleeping just as the adhan does. Its time is
                // the prayer's own time, offsets already applied above.
                val lead = prefs.reminderMinutes()
                if (lead > 0) {
                    val remindAt = at - lead * 60_000L
                    if (remindAt > now + 30_000L) {
                        val remindIntent = Intent(context, PrayerReceiver::class.java).apply {
                            putExtra("remind", lead)
                            putExtra("name", name)
                            putExtra("place", city.name)
                            putExtra("time", TimeFormat.clock(hours, Prefs(context).hour24()))
                        }
                        val remindPending = PendingIntent.getBroadcast(
                            context, REQ_BASE + 50 + idx + dayShift * 10, remindIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        try {
                            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, remindAt, remindPending)
                        } catch (t: Throwable) {
                            manager.set(AlarmManager.RTC_WAKEUP, remindAt, remindPending)
                        }
                    }
                }
            }
        }
        book(0)
        book(1)
    }

    fun cancelAll(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        for (dayShift in 0..1) {
            for (idx in 0..4) {
                val remind = Intent(context, PrayerReceiver::class.java)
                manager.cancel(
                    PendingIntent.getBroadcast(
                        context, REQ_BASE + 50 + idx + dayShift * 10, remind,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
                val intent = Intent(context, PrayerReceiver::class.java)
                val pending = PendingIntent.getBroadcast(
                    context, REQ_BASE + idx + dayShift * 10, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                manager.cancel(pending)
            }
        }
    }
}

/** The reminder ten minutes out: the prayer card's own information, quiet. */
private fun showReminder(context: Context, name: String, time: String, lead: Int) {
    val minutes = TimeFormat.arabic(lead)
    val whenText = context.getString(
        if (lead <= 10) R.string.notif_reminder_in else R.string.notif_reminder_in_long, minutes
    )
    val views = android.widget.RemoteViews(context.packageName, R.layout.notification_reminder)
    views.setTextViewText(R.id.tvNName, name)
    views.setTextViewText(R.id.tvNTime, time)
    views.setTextViewText(R.id.tvNWhen, whenText)

    val open = PendingIntent.getActivity(
        context, 3, Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notification = NotificationCompat.Builder(context, PrayerAlarm.CH_REMINDER)
        .setSmallIcon(R.drawable.ic_notification)
        .setStyle(NotificationCompat.DecoratedCustomViewStyle())
        .setCustomContentView(views)
        .setContentTitle(name)
        .setContentText(whenText)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setAutoCancel(true)
        .setContentIntent(open)
        .build()
    try {
        (context.getSystemService(NotificationManager::class.java))
            ?.notify(9000 + name.hashCode(), notification)
    } catch (t: Throwable) {
        // no notification permission; nothing else to do here
    }
}

/** Fires at the prayer time and puts the alert on screen. */
class PrayerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("name") ?: return
        val place = intent.getStringExtra("place") ?: ""
        val nightRule = intent.getBooleanExtra("nightRule", false)
        val time = intent.getStringExtra("time") ?: ""
        PrayerAlarm.ensureChannels(context)

        val lead = intent.getIntExtra("remind", 0)
        if (lead > 0) {
            showReminder(context, name, time, lead)
            return
        }
        val prefs = Prefs(context)
        val channel = PrayerAlarm.channelFor(prefs.sound())

        val open = Intent(context, MainActivity::class.java)
        val contentIntent = PendingIntent.getActivity(
            context, 0, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (prefs.sound() == Prefs.SOUND_ADHAN) AdhanService.start(context)

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.alert_title, name))
            .setContentText(
                if (nightRule) context.getString(R.string.alert_body_night_rule, place, time)
                else context.getString(R.string.alert_body, place, time)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .apply {
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
                    when (prefs.sound()) {
                        // the service is playing it; the notification stays quiet
                        Prefs.SOUND_ADHAN -> setSound(null)
                        Prefs.SOUND_SILENT -> setSound(null)
                        else -> setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                    }
                }
            }
            .build()

        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.notify(name.hashCode(), notification)
        } catch (t: Throwable) {
            // notification permission not granted; nothing else to do here
        }

        // Re-book the next day's alarms so the chain never stops.
        PrayerAlarm.scheduleAll(context)
    }
}

/** After a reboot the alarm queue is empty, so put it back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) PrayerAlarm.scheduleAll(context)
    }
}
