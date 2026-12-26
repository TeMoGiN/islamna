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

/**
 * تنبيه ورد الحفظ: one reminder a day at the time he chose, on the same alarm path
 * the adhan and the adhkar reminders use, so it arrives with the app closed and is
 * booked again after a restart.
 */
object MemoriseAlarm {

    private const val CHANNEL = "memorise_reminder"
    private const val REQ = 6300
    private const val NOTIF = 78000

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, AppText.s(context, R.string.memorise_channel), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = AppText.s(context, R.string.memorise_channel_desc)
                if (sound != null) setSound(sound, attrs)
                enableVibration(true)
            }
        )
    }

    fun schedule(context: Context) {
        ensureChannel(context)
        val plan = Memorise.plan(context) ?: return
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pending(context)
        if (!plan.remind) {
            manager.cancel(pending)
            return
        }
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, plan.hour)
        cal.set(Calendar.MINUTE, plan.minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val now = System.currentTimeMillis()
        if (cal.timeInMillis <= now + 1_000L) cal.add(Calendar.DAY_OF_MONTH, 1)
        PrayerAlarm.book(context, manager, cal.timeInMillis, pending)
    }

    private fun pending(context: Context): PendingIntent {
        val intent = Intent(context, MemoriseReceiver::class.java)
        return PendingIntent.getBroadcast(
            context, REQ, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun openIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, REQ + 1,
        Intent(context, MemoriseActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/** Fires at the plan's time and puts the day's portion on the shade. */
class MemoriseReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        MemoriseAlarm.ensureChannel(context)
        // Re-book first: tomorrow's reminder is in place before anything below can fail.
        MemoriseAlarm.schedule(context)
        val plan = Memorise.plan(context) ?: return
        if (!plan.remind) return
        val portion = Memorise.portion(context, plan)
        val due = Memorise.due(context, plan)
        if (portion.isEmpty() && due.isEmpty()) return
        val body = buildString {
            if (portion.isNotEmpty()) {
                append(
                    context.getString(
                        R.string.memorise_notif_new,
                        TimeFormat.arabic(portion.first()), TimeFormat.arabic(portion.last())
                    )
                )
            }
            if (due.isNotEmpty()) {
                if (isNotEmpty()) append(" · ")
                append(context.getString(R.string.memorise_notif_due, TimeFormat.arabic(due.size)))
            }
        }
        val notification = NotificationCompat.Builder(context, "memorise_reminder")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(AppText.s(context, R.string.memorise_title))
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(MemoriseAlarm.openIntent(context))
            .build()
        try {
            context.getSystemService(NotificationManager::class.java)
                ?.notify(78000, notification)
        } catch (t: Throwable) {
            // no notification permission; the settings screen already says so
        }
    }
}
