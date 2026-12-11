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
 * The four daily adhkar reminders. Each has its own switch and its own time, and
 * each opens the adhkar screen it belongs to, not the front door.
 *
 * They ride the same alarm path the prayers do, request code for request code
 * apart: an adhkar reminder and a prayer landing in the same minute are two
 * separate bookings, and neither replaces the other.
 */
object AdhkarAlarm {

    const val CH_ADHKAR = "adhkar_reminder_high"
    private const val REQ_BASE = 6100
    private const val NOTIF_BASE = 77000

    /** One reminder: its own switch, its own time, and the screen it opens. */
    data class Item(
        val key: String,
        val titleRes: Int,
        val kind: String,
        val defaultHour: Int,
        val defaultMinute: Int
    )

    val ITEMS = listOf(
        Item("waking", R.string.waking_adhkar, Adhkar.KIND_WAKING, 7, 0),
        Item("morning", R.string.morning_adhkar, Adhkar.KIND_MORNING, 7, 35),
        Item("evening", R.string.evening_adhkar, Adhkar.KIND_EVENING, 17, 0),
        Item("sleep", R.string.sleep_adhkar, Adhkar.KIND_SLEEP, 22, 30)
    )

    fun indexOf(key: String): Int = ITEMS.indexOfFirst { it.key == key }

    fun hour(prefs: Prefs, item: Item): Int = prefs.adhkarHour(item.key, item.defaultHour)

    fun minute(prefs: Prefs, item: Item): Int = prefs.adhkarMinute(item.key, item.defaultMinute)

    /** "٧:٣٥ ص" for the settings row. */
    fun label(context: Context, item: Item): String {
        val prefs = Prefs(context)
        return TimeFormat.clock(hour(prefs, item) + minute(prefs, item) / 60.0, prefs.hour24())
    }

    /** A channel of its own: these are reminders, not the adhan. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CH_ADHKAR) != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        manager.createNotificationChannel(
            NotificationChannel(
                CH_ADHKAR,
                context.getString(R.string.channel_adhkar),
                // HIGH is what makes it a heads-up banner rather than a card in the shade
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_adhkar_desc)
                if (sound != null) setSound(sound, attrs)
                enableVibration(false)
            }
        )
    }

    /**
     * Books the next firing of every reminder that is switched on, and drops the
     * booking of any that is off. Safe to call as often as needed: each reminder
     * has one request code, so re-booking replaces its own alarm and nothing else.
     */
    fun scheduleAll(context: Context) {
        ensureChannel(context)
        val prefs = Prefs(context)
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        for ((idx, item) in ITEMS.withIndex()) {
            val pending = pendingFor(context, idx, item)
            if (!prefs.adhkarOn(item.key)) {
                manager.cancel(pending)
                continue
            }
            val at = nextAt(hour(prefs, item), minute(prefs, item), now)
            PrayerAlarm.book(context, manager, at, pending, alarmClockFallback = false)
        }
    }

    /** The next time this clock time comes round: today if it is still ahead. */
    fun nextAt(hour: Int, minute: Int, now: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = now
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= now + 1_000L) cal.add(Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }

    private fun pendingFor(context: Context, idx: Int, item: Item): PendingIntent {
        val intent = Intent(context, AdhkarReceiver::class.java).apply {
            putExtra("key", item.key)
            putExtra("kind", item.kind)
            putExtra("title", context.getString(item.titleRes))
        }
        return PendingIntent.getBroadcast(
            context, REQ_BASE + idx, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cancelAll(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        for ((idx, item) in ITEMS.withIndex()) manager.cancel(pendingFor(context, idx, item))
    }

    /** Opens the adhkar screen this reminder belongs to. */
    fun openIntent(context: Context, kind: String, idx: Int): PendingIntent {
        val open = Intent(context, AdhkarActivity::class.java)
            .putExtra(AdhkarActivity.EXTRA_KIND, kind)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context, REQ_BASE + 20 + idx, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * The two reminder lines. They are cut from the bundled mushaf text by
     * tools/make_adhkar_verses.py, never typed here, so the notification and the
     * mushaf show the same characters.
     */
    fun verseLines(context: Context): List<String> = try {
        val text = context.assets.open("adhkar_reminder.json")
            .bufferedReader().use { it.readText() }
        val arr = org.json.JSONObject(text).optJSONArray("lines")
        (0 until (arr?.length() ?: 0))
            .mapNotNull { arr?.optString(it) }
            .filter { it.isNotBlank() }
    } catch (t: Throwable) {
        emptyList()
    }

    fun notificationId(key: String): Int = NOTIF_BASE + (indexOf(key).coerceAtLeast(0))
}

/** Fires at an adhkar time and puts a reminder on screen that opens that screen. */
class AdhkarReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.getStringExtra("key") ?: return
        val kind = intent.getStringExtra("kind") ?: Adhkar.KIND_MORNING
        val title = intent.getStringExtra("title") ?: ""
        AdhkarAlarm.ensureChannel(context)
        // Re-book first, exactly as the prayer path does: the chain for tomorrow is
        // in place before anything below can fail.
        AdhkarAlarm.scheduleAll(context)

        val prefs = Prefs(context)
        if (!prefs.adhkarOn(key)) return

        val idx = AdhkarAlarm.indexOf(key).coerceAtLeast(0)
        // The card carries the adhkar's own name and two lines of the verse. The
        // collapsed card shows the first line; the rest is there when it is pulled
        // open, rather than cut off in the middle.
        val lines = AdhkarAlarm.verseLines(context)
        val body = if (lines.isEmpty()) context.getString(R.string.notif_adhkar_body) else lines.first()
        val notification = NotificationCompat.Builder(context, AdhkarAlarm.CH_ADHKAR)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .apply {
                if (lines.size > 1) {
                    setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
                }
            }
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(AdhkarAlarm.openIntent(context, kind, idx))
            .build()
        try {
            context.getSystemService(NotificationManager::class.java)
                ?.notify(AdhkarAlarm.notificationId(key), notification)
        } catch (t: Throwable) {
            // no notification permission; the settings row already says so
        }
    }
}
