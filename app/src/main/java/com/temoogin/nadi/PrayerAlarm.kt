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
    const val CH_REMINDER = "prayer_reminder_high"
    private const val REQ_BASE = 4200

    /** The same keys Prefs uses for the per-prayer switch, in scheduling order. */
    val PRAYER_KEYS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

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
        run {
            manager.createNotificationChannel(
                NotificationChannel(
                    AdhanService.CH_PLAY,
                    AppText.s(context, R.string.channel_adhan_play),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = AppText.s(context, R.string.channel_adhan_play_desc)
                    setSound(null, null)
                    enableVibration(true)
                }
            )
        }
        run {
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            manager.createNotificationChannel(
                NotificationChannel(CH_NOTIFY, AppText.s(context, R.string.sound_notify), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = AppText.s(context, R.string.channel_prayer_desc)
                    if (sound != null) setSound(sound, attrs)
                    enableVibration(true)
                }
            )
        }
        run {
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            // HIGH, so the ten-minute reminder is a banner over whatever is on
            // screen rather than a card waiting in the shade. A new id, because a
            // channel's importance is fixed once it exists.
            manager.createNotificationChannel(
                NotificationChannel(CH_REMINDER, AppText.s(context, R.string.channel_reminder), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = AppText.s(context, R.string.channel_reminder_desc)
                    if (sound != null) setSound(sound, attrs)
                    enableVibration(false)
                }
            )
        }
        // 0.25.24 shipped this one at IMPORTANCE_DEFAULT. An existing channel's
        // importance can be lowered but never raised, so the reminder moved to a
        // new id and the old entry is only a dead line in the phone's settings.
        manager.deleteNotificationChannel("prayer_reminder")

        run {
            manager.createNotificationChannel(
                NotificationChannel(CH_SILENT, AppText.s(context, R.string.sound_silent), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = AppText.s(context, R.string.channel_prayer_desc)
                    setSound(null, null)
                    enableVibration(true)
                }
            )
        }
    }

    /**
     * Books every prayer ahead, today and tomorrow.
     *
     * Every pending alarm this object owns is cancelled first. Without that, a
     * booking that skips a prayer already past leaves the alarm booked for the same
     * request code from the last schedule - the previous place's time, or the time
     * before a settings change - armed and waiting to ring at the wrong minute.
     */
    fun scheduleAll(context: Context) {
        ensureChannels(context)
        cancelAll(context)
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
            // Noon, not midnight: a clock change lands in the small hours in every
            // zone that has one, so noon is past it.
            val offset = tz.getOffset(midnight + 12L * 3_600_000L) / 3_600_000.0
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
            // Umm al-Qura and Qatar fix isha 90 minutes after maghrib instead of by
            // a twilight angle. The home screen already honours that; the alarm has
            // to fire on the same time the screen shows.
            val ishaHours =
                if (method.ishaAngle <= 0.0) {
                    PrayerMath.fixHour(times.maghrib + 1.5 + prefs.adjust("isha") / 60.0)
                } else {
                    times.isha
                }
            val prayers = listOf(
                Triple(0, context.getString(R.string.fajr), times.fajr),
                Triple(1, context.getString(R.string.dhuhr), times.dhuhr),
                Triple(2, context.getString(R.string.asr), times.asr),
                Triple(3, context.getString(R.string.maghrib), times.maghrib),
                Triple(4, context.getString(R.string.isha), ishaHours)
            )
            for ((idx, name, hours) in prayers) {
                val at = PrayerMath.instantOf(midnight, hours, tz)
                if (at <= now + 30_000L) continue
                val intent = Intent(context, PrayerReceiver::class.java).apply {
                    putExtra("key", PRAYER_KEYS[idx])
                    putExtra("name", name)
                    putExtra("place", city.name)
                    putExtra("time", TimeFormat.clock(hours, Prefs(context).hour24()))
                    putExtra("nightRule", times.usedNightRule && (idx == 0 || idx == 4))
                }
                val pending = PendingIntent.getBroadcast(
                    context, REQ_BASE + idx + dayShift * 10, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                book(context, manager, at, pending)

                // تنبيهات الأذكار المربوطة بالمواقيت: الصباح بعد الفجر، المساء بعد العصر،
                // وأذكار بعد الصلاة بعد كل واحدة من الخمس. بتتحرك مع المواقيت طول السنة.
                run {
                    val p = Prefs(context)
                    val morning = AdhkarAlarm.item("morning")
                    val evening = AdhkarAlarm.item("evening")
                    val every = AdhkarAlarm.item("after_prayer")
                    if (morning != null && idx == 0 && p.adhkarOn(morning.key)) {
                        AdhkarAlarm.bookTied(
                            context, morning,
                            at + p.adhkarOffset(morning.key, 30) * 60_000L, idx
                        )
                    }
                    if (evening != null && idx == 2 && p.adhkarOn(evening.key)) {
                        AdhkarAlarm.bookTied(
                            context, evening,
                            at + p.adhkarOffset(evening.key, 30) * 60_000L, idx
                        )
                    }
                    if (every != null && p.adhkarOn(every.key)) {
                        AdhkarAlarm.bookTied(
                            context, every,
                            at + p.adhkarOffset(every.key, 10) * 60_000L, idx
                        )
                    }
                }

                // The reminders before it, on the same exact path, so they survive
                // the phone sleeping just as the adhan does. Their times are the
                // prayer's own time, offsets already applied above. Two of them: the
                // card at the lead in Settings, then the card and the spoken sentence
                // at the fixed five minutes.
                for ((slot, lead) in reminderLeads(prefs.remindFor(PRAYER_KEYS[idx])).withIndex()) {
                    val remindAt = reminderAt(at, lead)
                    if (remindAt <= now + 30_000L) continue
                    val remindIntent = Intent(context, PrayerReceiver::class.java).apply {
                        putExtra("remind", lead)
                        // The card is posted for every lead; the sentence is spoken once,
                        // on the last call before the prayer.
                        putExtra("voice", lead == SECOND_LEAD_MINUTES)
                        putExtra("key", PRAYER_KEYS[idx])
                        putExtra("name", name)
                        putExtra("place", city.name)
                        putExtra("time", TimeFormat.clock(hours, Prefs(context).hour24()))
                    }
                    val remindPending = PendingIntent.getBroadcast(
                        context, REQ_BASE + 50 + slot * 40 + idx + dayShift * 10, remindIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    book(context, manager, remindAt, remindPending)
                }
            }
        }
        book(0)
        book(1)
    }

    /**
     * Books one alarm.
     *
     * An exact alarm is what the adhan needs, and on Android 12+ it is also what
     * lets the receiver start AdhanService from the background: the system allows a
     * foreground service start when it comes from an exact alarm, and refuses it
     * otherwise. So when the app may not set an exact alarm, the prayer alarm falls
     * back to setAlarmClock, which needs no permission and is always exact. A plain
     * set() would be delivered late by Doze and would not carry the exemption.
     */
    internal fun book(
        context: Context,
        manager: AlarmManager,
        at: Long,
        pending: PendingIntent
    ) {
        // setAlarmClock first, and not as a fallback.
        //
        // setExactAndAllowWhileIdle is exact in Android's own terms, but an OEM
        // that manages its own doze can still defer it, and a deferred adhan is a
        // late adhan: two minutes on a locked ColorOS phone. setAlarmClock is the
        // one alarm the system treats as a user's own alarm — it is never
        // deferred, it wakes the device, and it puts the alarm icon in the status
        // bar so he can see the app is armed.
        //
        // The exact call stays as the fallback for the case where setAlarmClock
        // refuses, and the plain inexact alarm is the last resort.
        try {
            val show = PendingIntent.getActivity(
                context, 1, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pending)
            return
        } catch (t: Throwable) {
            // some OEM builds reject an alarm clock for a non-alarm app
        }
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        if (canExact) {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
                return
            } catch (t: Throwable) {
                // the permission was revoked between the check and the call
            }
        }
        manager.set(AlarmManager.RTC_WAKEUP, at, pending)
    }

    /** The second reminder, in minutes before the prayer. Fixed, not a setting. */
    const val SECOND_LEAD_MINUTES = 5

    /**
     * Every lead a reminder is booked for: the one in Settings and the fixed five
     * minutes, never the same twice and never a lead that is not in the future.
     */
    fun reminderLeads(settingsLead: Int): List<Int> =
        listOf(settingsLead, SECOND_LEAD_MINUTES).filter { it > 0 }.distinct().sortedDescending()

    /** The moment the reminder is due: the prayer's own time minus the lead. */
    fun reminderAt(prayerAt: Long, leadMinutes: Int): Long =
        prayerAt - leadMinutes.coerceAtLeast(0) * 60_000L

    fun cancelAll(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        // Every code scheduleAll can book: two days, five prayers, and the two
        // reminder slots in front of each. A code left out here is an alarm that
        // outlives the schedule that made it.
        for (dayShift in 0..1) {
            for (idx in 0..4) {
                for (slot in 0..1) {
                    val remind = Intent(context, PrayerReceiver::class.java)
                    manager.cancel(
                        PendingIntent.getBroadcast(
                            context, REQ_BASE + 50 + slot * 40 + idx + dayShift * 10, remind,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                    )
                }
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
    val whenText = AppText.s(
        context,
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
open class PrayerReceiver : BroadcastReceiver() {

    /**
     * The one thing a test stands in for: starting the audio. Everything else in
     * this receiver is the real path.
     */
    protected open fun startAdhan(context: Context, notifId: Int) {
        AdhanService.start(context, notifId = notifId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("name") ?: return
        val place = intent.getStringExtra("place") ?: ""
        val nightRule = intent.getBooleanExtra("nightRule", false)
        val time = intent.getStringExtra("time") ?: ""
        PrayerAlarm.ensureChannels(context)

        val lead = intent.getIntExtra("remind", 0)
        if (lead > 0) {
            showReminder(context, name, time, lead)
            // The spoken sentence, when the build carries this prayer's clip and the
            // phone is not in silent, vibrate or do-not-disturb: a spoken reminder in a
            // silent room is the one thing silent mode exists to prevent.
            val voiceKey = if (intent.getBooleanExtra("voice", false)) {
                intent.getStringExtra("key").orEmpty()
            } else {
                ""
            }
            if (voiceKey.isNotEmpty() &&
                ReminderVoice.hasClip(context, voiceKey) &&
                !ReminderVoice.heldBack(context)
            ) {
                ReminderVoice.start(context, voiceKey)
            }
            return
        }
        val prefs = Prefs(context)
        val key = intent.getStringExtra("key") ?: ""
        // One alert per prayer: if this prayer already alerted in the last ten
        // minutes, this is a second delivery of the same thing — a leftover
        // booking, a re-armed alarm, anything — and he must not hear it twice.
        if (key.isNotEmpty()) {
            val nowMs = System.currentTimeMillis()
            val last = prefs.lastAlert(key)
            if (last > 0L && nowMs - last < 10 * 60_000L) return
            prefs.setLastAlert(key, nowMs)
        }
        // الصوت والتنبيه لكل صلاة على حدة: the prayer's own sound when he set one,
        // the app-wide one otherwise, so the row he changed is the one that changes.
        val sound = if (key.isEmpty()) prefs.sound() else prefs.soundFor(key)
        // A call that is up or ringing when the prayer lands: no sound at all, just the
        // card. The alarm stream is not ducked by the call, so playing would put the
        // adhan in his ear over the person talking.
        val inCall = runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            am.mode == android.media.AudioManager.MODE_IN_CALL ||
                am.mode == android.media.AudioManager.MODE_RINGTONE
        }.getOrDefault(false)
        val wantsAdhan = sound == Prefs.SOUND_ADHAN && !inCall &&
            (key.isEmpty() || prefs.alarmOn(key))
        val channel = if (inCall) PrayerAlarm.CH_SILENT else PrayerAlarm.channelFor(sound)

        val open = Intent(context, MainActivity::class.java)
        val contentIntent = PendingIntent.getActivity(
            context, 0, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(AppText.s(context, R.string.alert_title, name))
            // The adhan is a card now, not a screen: it comes down from the top and
            // stays in the shade with its own stop, so he can silence it without
            // leaving whatever he was doing.
            .addAction(
                0,
                AppText.s(context, R.string.alert_stop),
                PendingIntent.getService(
                    context, 5,
                    Intent(context, AdhanService::class.java)
                        .setAction(AdhanService.ACTION_STOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setContentText(
                (if (nightRule) context.getString(R.string.alert_body_night_rule, place, time)
                else context.getString(R.string.alert_body, place, time)) + fallbackNote(context, prefs)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .apply {
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
                    when (sound) {
                        // the service is playing it; the notification stays quiet
                        Prefs.SOUND_ADHAN -> setSound(null)
                        Prefs.SOUND_SILENT -> setSound(null)
                        else -> setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                    }
                }
            }
            .build()

        // The alert goes out before the audio: it is what tells him the prayer came,
        // and it must not depend on the service starting.
        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.notify(name.hashCode(), notification)
        } catch (t: Throwable) {
            // notification permission not granted; nothing else to do here
        }

        // Tomorrow's chain is re-booked after the audio has been asked for: the
        // service's foreground window is counted from this call, and the whole
        // prayer-time calculation in front of it was enough to miss that window on
        // a cold start on ColorOS.
        try {
            PrayerAlarm.scheduleAll(context)
        } catch (t: Throwable) {
            // the next alarm in the chain is lost at worst, never the adhan
        }

        if (wantsAdhan) {
            try {
                startAdhan(context, name.hashCode())
            } catch (t: Throwable) {
                // Android 12+ can refuse a foreground service started from the
                // background. The card is already on screen; give it a sound so the
                // prayer is still heard.
                audibleFallback(context, name, place, time, nightRule, contentIntent)
            }
        }
    }

    /** Says so, in the card, when the chosen recording is not on the device. */
    private fun fallbackNote(context: Context, prefs: Prefs): String {
        val chosen = prefs.adhanSound()
        if (chosen == AdhanSounds.BUNDLED) return ""
        if (AdhanSounds.isDownloaded(context, chosen)) return ""
        return " — " + context.getString(R.string.adhan_fallback_note)
    }

    /** The prayer card again, this time on the channel that carries the alarm tone. */
    private fun audibleFallback(
        context: Context,
        name: String,
        place: String,
        time: String,
        nightRule: Boolean,
        contentIntent: PendingIntent
    ) {
        val text = if (nightRule) AppText.s(context, R.string.alert_body_night_rule, place, time)
        else AppText.s(context, R.string.alert_body, place, time)
        val fallback = NotificationCompat.Builder(context, PrayerAlarm.CH_NOTIFY)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(AppText.s(context, R.string.alert_title, name))
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        try {
            context.getSystemService(NotificationManager::class.java)
                ?.notify(name.hashCode() + 1, fallback)
        } catch (t: Throwable) {
            // nothing left to try
        }
    }
}

/**
 * After a reboot the alarm queue is empty, and so it is after an update: installing
 * a new version stops the app and the system drops the alarms it had booked. Both
 * cases need the same answer, book them again, and neither should wait for him to
 * open the app.
 */
/**
 * A clock or a time zone that moves under a booked alarm makes it ring at the wrong
 * wall-clock minute: the alarms are absolute instants, the times are wall-clock. The
 * system says so, and the answer is to work the times out again.
 */
class TimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                PrayerAlarm.scheduleAll(context)
                PrayerWidgetProvider.refresh(context)
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            PrayerAlarm.scheduleAll(context)
            AdhkarAlarm.scheduleAll(context)
            MemoriseAlarm.schedule(context)
            // A new build is a new card. Without this the widget kept the layout of
            // the version before until some later alarm happened to repaint it, which
            // is why the card on the phone did not match the render that shipped.
            PrayerWidgetProvider.refresh(context)
        }
    }
}
