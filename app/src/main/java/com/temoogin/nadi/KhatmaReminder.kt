package com.temoogin.nadi

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

/**
 * A nudge when the khatma is behind, at most once a day and only when it is true.
 *
 * The check runs when the app is opened rather than on a timer: a reminder that fires
 * while he is not using the app would be noise, and opening the app is the moment the
 * count matters to him.
 */
object KhatmaReminder {

    private const val CHANNEL = "khatma"
    private const val ID = 4401

    fun maybeNotify(context: Context) {
        val prefs = Prefs(context)
        val state = Khatma.state(context)
        if (state.target <= 0) return
        if (state.ahead >= -1.0) return
        val today = Khatma.todayKey()
        if (prefs.lastKhatmaReminder() == today) return
        prefs.setLastKhatmaReminder(today)

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(CHANNEL) == null
        ) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    context.getString(R.string.khatma_channel),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val open = PendingIntent.getActivity(
            context, ID,
            Intent(context, KhatmaActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val share = ((state.remaining.toDouble()) / state.daysLeft).toInt().coerceAtLeast(1)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.khatma_reminder_title))
            .setContentText(
                context.getString(
                    R.string.khatma_reminder_body,
                    TimeFormat.arabic(share), TimeFormat.arabic(state.daysLeft)
                )
            )
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(ID, notification) }
    }
}
