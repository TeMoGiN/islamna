package com.temoogin.nadi

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

/**
 * The prayer card on the home screen: display only. It shows the next prayer, its
 * time, the countdown and today's five times, and it carries no control at all —
 * silencing an adhan stays a thing he does inside the app.
 */
class PrayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        push(context, manager, ids)
        WidgetRefresh.schedule(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PrayerWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) push(context, manager, ids)
            WidgetRefresh.schedule(context)
        }
    }

    override fun onDisabled(context: Context) {
        WidgetRefresh.cancel(context)
    }

    companion object {

        const val ACTION_REFRESH = "com.temoogin.nadi.WIDGET_REFRESH"

        private val NAME_IDS = intArrayOf(
            R.id.wFajrName, R.id.wDhuhrName, R.id.wAsrName, R.id.wMaghribName, R.id.wIshaName
        )
        private val TIME_IDS = intArrayOf(
            R.id.wFajrTime, R.id.wDhuhrTime, R.id.wAsrTime, R.id.wMaghribTime, R.id.wIshaTime
        )
        private val COL_IDS = intArrayOf(
            R.id.wColFajr, R.id.wColDhuhr, R.id.wColAsr, R.id.wColMaghrib, R.id.wColIsha
        )

        fun push(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val views = build(context, WidgetData.read(context))
            for (id in ids) manager.updateAppWidget(id, views)
        }

        fun build(context: Context, state: WidgetState): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_prayer)
            if (!state.hasCity) {
                views.setViewVisibility(R.id.wBody, View.GONE)
                views.setViewVisibility(R.id.wEmpty, View.VISIBLE)
                views.setTextViewText(R.id.wEmptyText, context.getString(R.string.widget_no_city))
            } else {
                views.setViewVisibility(R.id.wBody, View.VISIBLE)
                views.setViewVisibility(R.id.wEmpty, View.GONE)
                views.setTextViewText(R.id.wLabel, context.getString(R.string.next_prayer))
                views.setTextViewText(R.id.wNextName, state.nextName)
                views.setTextViewText(R.id.wNextTime, state.nextTime)
                views.setTextViewText(
                    R.id.wCountdownLabel,
                    context.getString(R.string.countdown_label_named, state.nextName)
                )
                views.setTextViewText(R.id.wCountdown, state.countdown)
                for (i in 0 until minOf(NAME_IDS.size, state.times.size)) {
                    views.setTextViewText(NAME_IDS[i], state.times[i].first)
                    views.setTextViewText(TIME_IDS[i], state.times[i].second)
                }
                // The coming prayer is marked in the row; every other column is plain.
                val nextIndex = state.times.indexOfFirst { it.first == state.nextName }
                for (i in COL_IDS.indices) {
                    val bg = if (i == nextIndex) R.drawable.bg_widget_marked else 0
                    views.setInt(COL_IDS[i], "setBackgroundResource", bg)
                }
            }
            // Tapping anywhere on the card opens the app; it changes nothing by itself.
            val open = Intent(context, MainActivity::class.java)
            views.setOnClickPendingIntent(
                R.id.widgetRoot,
                PendingIntent.getActivity(
                    context, 0, open,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            return views
        }
    }
}

/**
 * One wake-up at a time, and only as often as the countdown needs it. The alarm is
 * booked again by the receiver after every update, so the cadence follows the time
 * of day instead of running at a fixed rate.
 */
object WidgetRefresh {

    private const val REQUEST = 7301

    fun schedule(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val state = WidgetData.read(context)
        val delay = WidgetData.refreshDelayMillis(state.minutesLeft, state.hasCity)
        val at = System.currentTimeMillis() + delay
        runCatching {
            if (delay <= 60_000L) {
                // inside the last ten minutes: the minute has to land on the minute
                manager.setWindow(AlarmManager.RTC, at, 20_000L, pending(context))
            } else {
                // farther out the system may batch this with everything else it wakes for
                manager.set(AlarmManager.RTC, at, pending(context))
            }
        }
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pending(context))
    }

    private fun pending(context: Context): PendingIntent {
        val intent = Intent(context, PrayerWidgetProvider::class.java)
            .setAction(PrayerWidgetProvider.ACTION_REFRESH)
        return PendingIntent.getBroadcast(
            context, REQUEST, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
